# Shuzuko Home notifier

Dịch vụ nhỏ chạy trên Raspberry Pi cạnh Home Assistant. Nó nghe sự kiện của HA và gửi **thông báo FCM** tới app Shuzuko Home, chia theo từng thiết bị:

| Kênh trong app | Khi nào gửi |
|---|---|
| Tổng kết điện hằng ngày | 23:59 mỗi ngày: số điện + tiền điện hôm nay và tháng này (theo cấu hình giá trong app) |
| Aptomat & an toàn điện | Aptomat ngắt / có điện lại, dòng rò ≥ 10 mA, nhiệt độ aptomat ≥ 65°C, điện áp ≥ 255 V hoặc ≤ 180 V, thiết bị báo lỗi |
| Nồi chiên | Đã đủ nóng (rút rổ cho đồ ăn vào), nấu xong, tự huỷ làm nóng |
| Bếp từ | Nấu xong, không thấy nồi khi đang nấu, báo lỗi, quá nhiệt IGBT / đáy nồi |
| Sức khỏe | Sau mỗi lần cân: cân nặng, chênh lệch, điểm thể chất, mỡ, BMI |

Người dùng bật/tắt từng loại trong app (**Cài đặt → Thông báo**); notifier đọc lựa chọn đó từ Firestore trước khi gửi.

## Cài đặt trên Pi

1. Sao chép thư mục này lên Pi, vd `~/shuzuko-notifier`.
2. **Khoá Firebase** (giữ kín, không commit hay chia sẻ file này):
   Firebase Console → ⚙️ Project settings → **Service accounts** → **Generate new private key**,
   rồi đặt file tải về thành `~/shuzuko-notifier/secrets/service-account.json`.
3. **Token Home Assistant riêng**: HA → Hồ sơ → Bảo mật → Long-lived access tokens → tạo token `shuzuko-notifier`.
4. `cp .env.example .env` rồi điền `HA_TOKEN`.
5. Chạy:
   ```bash
   docker compose up -d --build
   docker compose run --rm shuzuko-notifier python notifier.py --test       # gửi 1 thông báo thử
   docker compose run --rm shuzuko-notifier python notifier.py --daily-now  # gửi tổng kết điện ngay
   docker compose logs -f
   ```

Ngưỡng cảnh báo và entity ID nằm trong `config.yaml`; sửa xong chạy `docker compose up -d --build`.
