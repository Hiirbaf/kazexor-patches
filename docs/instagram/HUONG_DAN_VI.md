# Hướng dẫn sử dụng Instagram X0R (100% Tiếng Việt • 100% Non-Root)

**Instagram X0R** là bộ **80 bản vá mô-đun** dành cho **Instagram (`457.0.0.55.73`)** trong **KazeXor Patches** — chạy mượt trên mọi máy Android thường (Android 9–15+), **không cần Root, Magisk, KernelSU hay LSPosed**.

## 1. Cài đặt qua Morphe Manager

1. Mở **Morphe Manager → Sources → `+`** và thêm nguồn:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Tải tệp cài đặt gốc **Instagram `457.0.0.55.73`** (`arm64-v8a` `.xapk` / `.apkm` chính chủ Meta).
3. Chọn bản vá **Instagram** (76 bản vá mặc định đã được chọn sẵn, hoặc bật thêm 4 tùy chọn mở rộng: *Nhân bản cài song song*, *Chặn CH Play tự cập nhật đè*, *Đổi tên ứng dụng*, *Hỗ trợ microG*).
4. Tại mục **Settings menu**, chọn ngôn ngữ mặc định **Tiếng Việt (`vi`)** (có thể đổi trực tiếp `VI / EN / AUTO` bất cứ lúc nào trong app).
5. Nhấn **Patch** và cài đặt bình thường.

## 2. 4 cách mở Trung tâm điều khiển `Instagram X0R`

- **Nút nổi `⚙ X0R` góc trên phải**: Hiện ngay trên cả màn hình đăng nhập lẫn Trang chủ (có thể tắt nếu thích giao diện tối giản).
- **Biểu ngữ `⚙ Instagram X0R • Cài đặt nâng cao`**: Nằm ngay trong màn hình Cài đặt gốc của Instagram.
- **Lối tắt màn hình chính**: Nhấn giữ biểu tượng Instagram → **Cài đặt Instagram X0R**.
- **Deep link trực tiếp**: Mở đường dẫn `zaxor-instagram://settings` (đã tích hợp vượt splash khởi động lạnh `Ig4aAppComponentFactory`).

## 3. Tính năng nổi bật

- **Chế độ Ẩn danh (Ghost Mode)**: Xem Tin, Livestream, ảnh nhanh (Instants) và ảnh/video tự hủy ẩn danh; ẩn Đã xem tin nhắn (vẫn tự xóa chấm chưa đọc trên máy bạn + tùy chọn tự đánh dấu đã xem sau khi trả lời), ẩn Đang nhập tin, ẩn Đang hoạt động, chặn phát hiện chụp/quay màn hình, làm sạch mã theo dõi link chia sẻ (`igsh`/`utm_*`), đổi tên miền nhúng (`kkinstagram.com`), mở liên kết ngoài trình duyệt an toàn.
- **Khóa PIN PBKDF2 & Proxy riêng**: Đặt mã PIN bảo vệ cả Instagram lẫn bảng điều khiển `Instagram X0R` (băm `PBKDF2WithHmacSHA256` 100.000 vòng + khóa tạm tăng dần sau 5 lần nhập sai + cờ `FLAG_SECURE` che đa nhiệm) và cấu hình máy chủ Proxy `HTTP` / `SOCKS5` riêng ngay trong mục **Khóa PIN, Khiên đa nhiệm & Proxy**.
- **Sạch quảng cáo & Meta AI**: Lọc quảng cáo Bảng tin, Reels, Tin, Khám phá, bài gợi ý, hợp tác trả phí, nút/thẻ Meta AI, nhãn Edits và hộp thoại ép bật thông báo.
- **Tập trung & Chống cuốn**: Bảng tin chỉ người theo dõi, ẩn Home/Explore/Stories/Bình luận/Lượt thích, chặn Reels hoàn toàn hoặc chặn vuốt vô tận, **Cổng tỉnh táo** (nhắc nghỉ sau hạn mức ngày, tạm nghỉ 15 phút) và **Khóa tập trung 24 giờ**.
- **Tải HD & Sáng tạo**: Tải ảnh/video/Reels/Tin độ phân giải cao về thư viện qua `MediaStore` (`Pictures/Instagram X0R`, `Movies/Instagram X0R`), nhấn giữ ảnh đại diện để tải HD, gửi link sang trình tải ngoài, nén ảnh tải lên chất lượng 100%, sửa lỗi mất chú thích nháp và theo dõi người hủy theo dõi hoàn toàn cục bộ không gọi thêm API.
- **Giao diện AMOLED & Hiển thị**: Nền đen tuyền `#000000` (bật/tắt tức thì), bảng màu nhấn, thanh tab Liquid Glass, ẩn/chọn tab mở mặc định, tắt HDR chói mắt (ép SDR), khóa tần số quét cao và lọc ánh sáng xanh ban đêm.
- **An toàn & Sao lưu**: Công tắc **Tạm dừng toàn bộ bản vá (`Master Pause`)**, chế độ **CrashGuard Safe Mode** tự kích hoạt khi phát hiện crash liên tiếp, trình dọn cache chạy nền, và **Sao lưu / Khôi phục JSON** (tự động loại bỏ mã PIN và cấu hình Proxy).
