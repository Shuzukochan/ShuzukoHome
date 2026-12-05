package shuzuko.home.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import shuzuko.home.ShuzukoApplication

/**
 * Nhận thông báo FCM do notifier trên Raspberry Pi gửi.
 * Notifier gửi tin "data" (category, title, body, tag) với độ ưu tiên cao, nên tin luôn tới đây —
 * kể cả khi app đang mở — và app tự hiện thông báo vào đúng kênh của từng thiết bị.
 */
class ShuzukoMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        ShuzukoApplication.instance.cloudStore.addFcmToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val category = NotificationCategory.fromId(data["category"]) ?: NotificationCategory.ENERGY_DAILY
        val title = data["title"] ?: message.notification?.title ?: return
        val body = data["body"] ?: message.notification?.body ?: ""
        AppNotifications.show(this, category, title, body, data["tag"])
    }
}
