package shuzuko.home.domain.model

enum class AppThemeMode(val title: String, val description: String) {
    SYSTEM("Theo hệ thống", "Tự động thay đổi theo cài đặt máy"),
    LIGHT("Chế độ sáng", "Giao diện sáng sủa, tinh tế"),
    DARK("Chế độ tối", "Giao diện tối hiện đại, bảo vệ mắt")
}
