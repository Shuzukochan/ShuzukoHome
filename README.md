<div align="center">

<img src="store-assets/app-icon-512.png" width="96" alt="Shuzuko Home" />

# Shuzuko Home

**Ứng dụng Android quản lý ngôi nhà thông minh qua Home Assistant**

Điện năng · Sức khỏe · Đèn · Nồi chiên · Máy tính · Thông báo đẩy

![Android](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Home Assistant](https://img.shields.io/badge/Home%20Assistant-2026.10-18BCF2?logo=homeassistant&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%C2%B7%20Firestore%20%C2%B7%20FCM-FFCA28?logo=firebase&logoColor=black)
![License](https://img.shields.io/badge/License-MIT-green)

<img src="store-assets/feature-graphic-1024x500.png" width="720" alt="Shuzuko Home" />

</div>

---

## Mục lục

- [Giới thiệu](#giới-thiệu)
- [Ảnh giao diện](#ảnh-giao-diện)
- [Tính năng](#tính-năng)
- [Kiến trúc](#kiến-trúc)
- [Công nghệ](#công-nghệ)
- [Yêu cầu phía Home Assistant](#yêu-cầu-phía-home-assistant)
- [Bắt đầu](#bắt-đầu)
- [Phát hành](#phát-hành)
- [Quyền riêng tư](#quyền-riêng-tư)
- [Giấy phép](#giấy-phép)

## Giới thiệu

Shuzuko Home gom các thiết bị trong nhà về một ứng dụng gọn, tiếng Việt, dễ dùng hằng ngày. Mọi số liệu lấy trực tiếp từ **Home Assistant** của bạn qua REST API và WebSocket (cập nhật realtime). Ứng dụng không tự bịa số liệu: chỗ nào Home Assistant chưa có dữ liệu thì hiện `--`.

Tài khoản đăng nhập bằng số điện thoại (Firebase Auth). Cấu hình máy chủ Home Assistant, giá điện và lựa chọn thông báo được lưu theo tài khoản trên Firestore, nên cài lại app hay đổi máy là có lại ngay.

## Ảnh giao diện

| Trang chủ | Điện năng | Sức khỏe | Cài đặt |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" width="200" alt="Trang chủ"> | <img src="docs/screenshots/energy.png" width="200" alt="Điện năng"> | <img src="docs/screenshots/health.png" width="200" alt="Sức khỏe"> | <img src="docs/screenshots/settings.png" width="200" alt="Cài đặt"> |

## Tính năng

| Mục | Nội dung |
|---|---|
| **Trang chủ** | Tóm tắt điện năng và sức khỏe, thiết bị đang hoạt động, bật/tắt đèn nhanh, máy tính, nồi chiên; trạng thái mạng trên tiêu đề |
| **Điện năng** | Công suất, điện áp, dòng điện theo thời gian thực từ aptomat thông minh; điện hôm nay/tháng này và tiền điện; biểu đồ theo ngày; điều khiển aptomat (bật/tắt, chống dòng rò, tự kiểm tra, khoá trẻ em) |
| **Giá điện** | Hai chế độ: **giá cố định** (vd phòng trọ) hoặc **bậc thang EVN** kèm VAT; không có giá nào gắn cứng trong code |
| **Sức khỏe** | Dữ liệu cân thông minh qua `bodymiscale`: cân nặng, điểm thể chất, mỡ, cơ, nước, BMI và các chỉ số khác; lịch sử và xu hướng; tự cập nhật ngay sau mỗi lần cân |
| **Đèn** | Bật/tắt, độ sáng, nhiệt độ màu, màu RGB, đổi tên; tắt tất cả |
| **Nồi chiên không dầu** | Nấu theo nhiệt độ/thời gian hoặc công thức mẫu, làm nóng trước, tạm dừng/tiếp tục/huỷ, theo dõi thời gian còn lại; xử lý đúng luồng làm nóng của nồi (đủ nóng → rút rổ → tự nấu, tự huỷ sau ~1 phút) |
| **Bếp từ** | Theo dõi thời gian thực bếp từ MQTT (ZCL01M): trạng thái nấu, chế độ mức lửa/nhiệt độ, hẹn giờ còn lại, nhiệt độ đáy nồi, nhiệt độ IGBT, điện áp, tải R21, phát hiện nồi, cảnh báo lỗi và nút dừng nấu từ xa |
| **Máy tính** | Bật máy từ xa (Wake on LAN), trạng thái bật/tắt (Ping); CPU, RAM, GPU, nhiệt độ, ổ đĩa, thời gian bật máy; ngủ, khoá, khởi động lại, tắt máy, ngủ đông, đăng xuất; điều khiển media đang phát (System Bridge) |
| **Mạng** | Router Xiaomi qua MiWiFi: trạng thái Internet, tốc độ, thiết bị đang kết nối, bật/tắt Wi-Fi, khởi động lại router |
| **Thông báo đẩy** | Tổng kết điện lúc 23:59 mỗi ngày; cảnh báo aptomat và an toàn điện; nồi chiên đủ nóng/nấu xong/tự huỷ; bếp từ nấu xong/không thấy nồi/báo lỗi/quá nhiệt; kết quả sau mỗi lần cân. Bật/tắt từng loại trong **Cài đặt → Thông báo** |

## Kiến trúc

```mermaid
flowchart LR
    subgraph Nha["Mạng trong nhà"]
        Dev["Thiết bị<br/>aptomat · cân · đèn · nồi chiên<br/>router · máy tính"]
        HA["Home Assistant<br/>(Raspberry Pi)"]
        N["Notifier<br/>(Docker, cùng Pi)"]
        Dev --> HA
        HA -- "WebSocket sự kiện" --> N
    end
    App["Shuzuko Home<br/>(Android)"]
    FB[("Firebase<br/>Auth · Firestore · FCM")]
    App -- "REST + WebSocket" --> HA
    App -- "tài khoản, cài đặt, FCM token" --> FB
    N -- "đọc cài đặt, gửi FCM" --> FB
    FB -- "thông báo đẩy" --> App
```

- **App** đọc toàn bộ trạng thái một lần qua `GET /api/states`, sau đó nghe `state_changed` qua WebSocket để cập nhật từng thiết bị. Lệnh điều khiển gửi qua `POST /api/services/...`.
- **Notifier** là dịch vụ Python nhỏ chạy cạnh Home Assistant, theo dõi sự kiện và gửi thông báo FCM tới từng người dùng theo lựa chọn của họ trên Firestore. Xem [notifier/README.md](notifier/README.md).

### Cấu trúc mã nguồn

```
app/src/main/java/shuzuko/home/
├── data/
│   ├── local/          # PreferencesManager: cấu hình, bộ nhớ đệm
│   ├── remote/         # UserCloudStore: Firestore (cấu hình HA, giá điện, thông báo, FCM token)
│   └── repository/     # AuthRepositoryImpl, HomeAssistantRepositoryImpl, PcSupport
├── domain/
│   ├── model/          # PowerMeterData, MijiaScaleData, AirFryerData, PcData, ElectricityPricing...
│   └── repository/     # Interface của repository
├── notifications/      # Kênh thông báo, FirebaseMessagingService
└── ui/
    ├── screens/        # auth, dashboard, home (điện năng), health, devices, settings, main
    ├── components/     # Thành phần dùng chung
    ├── navigation/
    └── theme/
notifier/               # Dịch vụ gửi thông báo chạy trên Pi (Python, Docker)
store-assets/           # Biểu tượng, ảnh giới thiệu cho Google Play
cloudflare-pages-*/     # Trang chính sách quyền riêng tư và yêu cầu xoá tài khoản
```

## Công nghệ

- **Kotlin 2.2**, **Jetpack Compose** (BOM 2026.02), **Material 3**
- **OkHttp** cho REST và WebSocket tới Home Assistant
- **Firebase**: Authentication (OTP số điện thoại), Cloud Firestore, Cloud Messaging
- **R8** rút gọn mã và tài nguyên cho bản release
- Android **9 (API 28)** trở lên, target API 37
- Notifier: **Python 3.12**, `aiohttp`, `firebase-admin`, Docker Compose

## Yêu cầu phía Home Assistant

Ứng dụng tự nhận thiết bị theo entity; integration nào chưa cài thì mục tương ứng sẽ không hiện.

| Thiết bị | Integration |
|---|---|
| Aptomat, nồi chiên, đèn Xiaomi/Yeelight | [hass-xiaomi-miot](https://github.com/al-one/hass-xiaomi-miot) |
| Bếp từ Xiaomi Mijia ZCL01M | [MQTT Discovery](https://www.home-assistant.io/integrations/mqtt/) (`sensor.bep_tu_zcl01m_*`) |
| Cân thông minh | [bodymiscale](https://github.com/dckiller51/bodymiscale) |
| Router Xiaomi | [MiWiFi](https://github.com/dmamontov/hass-miwifi) |
| Điện năng theo ngày/tháng | `utility_meter` (vd `sensor.dien_hom_nay`, `sensor.dien_thang_nay`) |
| Máy tính Windows | [System Bridge](https://www.home-assistant.io/integrations/system_bridge), [Wake on LAN](https://www.home-assistant.io/integrations/wake_on_lan), [Ping](https://www.home-assistant.io/integrations/ping) |

Máy tính được nhận theo tiền tố entity của System Bridge (`sensor.<tên>_load`). Nên đặt tên nút Wake on LAN là `button.<tên>_wake_on_lan` và cảm biến ping là `binary_sensor.<tên>_ping` để app ghép đúng vào cùng một máy.

## Bắt đầu

### Build trên máy

1. Cài **Android Studio** (bản có AGP 9.4) và JDK đi kèm.
2. Tạo project Firebase cho package `shuzuko.home`, bật **Phone Authentication**, **Firestore** và **Cloud Messaging**, rồi đặt `google-services.json` vào `app/`.
3. Build bản debug:
   ```bash
   ./gradlew assembleDebug
   ```
4. Bản release cần `app/keystore.jks` và các biến môi trường ký:
   ```bash
   export SIGNING_STORE_PASSWORD=...
   export SIGNING_KEY_ALIAS=...
   export SIGNING_KEY_PASSWORD=...
   ./gradlew bundleRelease
   ```

> `google-services.json`, keystore và mọi file bí mật đều nằm trong `.gitignore`; không commit chúng.

### Kết nối Home Assistant

Mở app → đăng nhập → **Cài đặt → Mạng & Kết nối**, nhập địa chỉ Home Assistant và một **Long-lived access token** (HA → Hồ sơ → Bảo mật). Cấu hình được lưu theo tài khoản và tự khôi phục trên máy khác.

### Thông báo đẩy

Làm theo [notifier/README.md](notifier/README.md) để chạy notifier trên Pi (cần khoá service account Firebase và một token Home Assistant riêng).

## Phát hành

Mỗi lần merge vào `main`, GitHub Actions ([deploy-closed-test.yml](.github/workflows/deploy-closed-test.yml)) build AAB đã ký và đẩy lên kênh **Closed Testing** của Google Play. `versionCode`/`versionName` tăng theo số lần chạy workflow, và nội dung commit merge được dùng làm ghi chú phiên bản. Thay đổi chỉ ở tài liệu hoặc notifier không kích hoạt bản build mới.

Quy trình làm việc:

1. Tạo nhánh `feat/...` hoặc `fix/...` từ `main`
2. Mở Pull Request, kiểm tra trên máy thật
3. Merge vào `main` → tự động phát hành bản thử nghiệm

Secrets cần có trên GitHub: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEYSTORE_ALIAS`, `GOOGLE_SERVICES_JSON_BASE64`, `SERVICE_ACCOUNT_JSON`.

## Quyền riêng tư

- [Chính sách quyền riêng tư](cloudflare-pages-privacy/index.html)
- [Yêu cầu xoá tài khoản và dữ liệu](cloudflare-pages-delete-account/index.html)

App chỉ lưu trên cloud những gì cần để đồng bộ giữa các máy: thông tin tài khoản, địa chỉ và token Home Assistant, cấu hình giá điện, lựa chọn thông báo và FCM token. Số liệu thiết bị được đọc trực tiếp từ Home Assistant của bạn.

## Tình trạng

Ứng dụng đang được dùng hằng ngày và phát triển tiếp. Lỗi phát hiện được sửa qua Pull Request.

## Giấy phép

Phát hành theo [MIT License](LICENSE) · © 2026 Shuzukochan

Tên **Shuzuko Home**, biểu tượng ứng dụng và ảnh quảng bá trong `store-assets/` không nằm trong phạm vi giấy phép — vui lòng không dùng chúng cho bản phát hành của bạn.
