# Messenger X0R — Hướng Dẫn Toàn Tập 100% Tiếng Việt (`51` Bản Vá Non-Root)

Tài liệu tiếng Việt đầy đủ dành cho **Messenger X0R** (`com.facebook.orca` — xác thực trên bản `589.0.0.118.98` `arm64-v8a` `nodpi`, tương thích cấu trúc tiến tiếp với `588.1.0.66.98` và các bản mới hơn).

- **100% Không Cần Root (Non-Root):** Hoạt động hoàn toàn trong sandbox ứng dụng Android chuẩn, không cần Magisk, KernelSU, LSPosed hay quyền root.
- **100% Tiếng Việt Thuần & Song Ngữ Tức Thì (`Tiếng Việt` / `English` / `Tự động`):**
  - Toàn bộ menu điều khiển `Messenger X0R`, hộp thoại, nút nổi Quicksnap/Xem 1 lần, thông báo lỗi, Nhật ký tin nhắn, Nhật ký chẩn đoán và lối tắt màn hình chính đều hỗ trợ **100% Tiếng Việt chuẩn tự nhiên** (và có thể chuyển sang `English` hoặc `Tự động` ngay trong 1 chạm).
  - Hỗ trợ **chọn sẵn bản 100% Tiếng Việt** ngay khi vá trong Morphe Manager (`Settings menu` → **Default settings language** → **`Tiếng Việt`**) hoặc cài bản APK Tiếng Việt sẵn (`-vi`) để mở lên là Tiếng Việt 100% ngay cả trên điện thoại đặt ngôn ngữ hệ thống tiếng Anh.

---

## 1. Cách Mở Trung Tâm Điều Khiển `Messenger X0R`

1. **Trong Cài đặt Messenger:** Mở ảnh đại diện → Cài đặt → chạm nút nổi xanh **`⚙ Messenger X0R • Cài đặt nâng cao`** góc dưới phải.
2. **Nút nổi nhanh trên màn hình Đoạn chat:** Chạm viên thuốc **`⚙ X0R`** nhỏ gọn ở góc trên phải (có thể bật/tắt trực tiếp trong cài đặt).
3. **Lối tắt màn hình chính:** Nhấn giữ biểu tượng ứng dụng Messenger → chọn **`Cài đặt Messenger X0R`**.
4. **Liên kết trực tiếp (Deep Link):** Mở `zaxor-messenger://settings` (hoạt động cả khi ứng dụng đang tắt hoàn toàn).

---

## 2. Bộ Tính Năng Quicksnap & Ảnh/Video Xem 1 Lần (`View Once`)

### Xem lại không giới hạn & Chống báo đã xem (`Xem lại Quicksnap & Ảnh xem 1 lần`)
- Chặn đồng bộ đánh dấu đã xem cục bộ, chặn hẹn giờ đồng bộ `WorkManager` và chặn truy vấn GraphQL `FBQuicksnapMarkSeenMutation` cho **Quicksnap**.
- Chặn toàn bộ 4 đường báo đã xem/hết hạn cho **Ảnh/Video xem 1 lần (`View Once`)**: chat thường (`EphemeralMediaOptimisticWriteHelper`), GraphQL (`UpdateEphemeralMediaStateMutation` & `ExecuteEphemeralMediaAction`), và chat mã hóa đầu cuối E2EE (`SdkViewOnceActionSendBinder` + `MailboxFeature` MSYS).
- Có thể bật/tắt trực tiếp không cần khởi động lại ứng dụng.

### Lưu ảnh & video vào thư viện (`Lưu ảnh & video Quicksnap / Xem 1 lần`)
- Hiển thị nút nổi **`💾 Lưu`** (kéo thả tùy vị trí) khi mở **Quicksnap** và **Ảnh/Video xem 1 lần** kiểu cũ.
- Mở khóa trực tiếp nút **Lưu** và **Chuyển tiếp** gốc của Messenger đối với **Ảnh/Video xem 1 lần E2EE** (`MediaViewFragment`).
- Hỗ trợ tùy chọn **`Tự động lưu Quicksnap khi mở xem`** ngay đầu bảng điều khiển `Messenger X0R` — tự động lưu từng ảnh/video Quicksnap mới mở kể cả khi vuốt liên tiếp (có chống lưu trùng).
- Lưu qua `MediaStore` chuẩn Android (không cần root, tự nhận diện đúng định dạng JPEG/PNG/WebP/MP4) vào:
  - Ảnh: `Pictures/MessengerX0R/Quicksnap/` và `Pictures/MessengerX0R/ViewOnce/`
  - Video: `Movies/MessengerX0R/Quicksnap/` và `Movies/MessengerX0R/ViewOnce/`

### Gửi Quicksnap cho tất cả bạn bè chỉ với 1 chạm (`Chọn tất cả người nhận Quicksnap`)
- Tự động gắn nút nổi **`✓ Chọn tất cả`** (kéo thả được) trong cả màn hình **Chọn người nhận Quicksnap** lẫn **Trình chỉnh sửa danh sách bạn bè Quicksnap**.
- Tự động nạp tiếp các trang bạn bè kế tiếp (tối đa 8 trang / 800 người) và tích chọn sạch sẽ, tự bỏ qua tiêu đề nhóm để không bao giờ gây lỗi.
- Khi đang tìm kiếm bạn bè, nút chỉ chọn đúng danh sách kết quả tìm kiếm (nếu tìm kiếm ra 0 kết quả thì không tích nhầm toàn bộ danh bạ).
- Chạm lại lần nữa để chuyển sang **`✕ Bỏ chọn`** toàn bộ chỉ trong 1 chạm.

### Chụp & quay màn hình không báo (`Cho phép chụp & quay màn hình không báo`)
- Gỡ chặn `FLAG_SECURE` trên cả Quicksnap, Ảnh/Video xem 1 lần (cũ & E2EE) bằng kỹ thuật thay thế lệnh 1-đổi-1 an toàn nhánh nhảy.
- Chặn cảm biến chụp/quay màn hình trên Android 14/15 (`registerScreenCaptureCallback`, `addScreenRecordingCallback`) và chặn gửi báo cáo `SCREENSHOT` lên máy chủ Meta.
- Tích hợp **khiên chống xung đột tự động** với tính năng **Khóa riêng tư & ẩn xem trước đa nhiệm** (kèm thông báo tiếng Việt rõ ràng khi bật một trong hai).

---

## 3. Cách Cài Đặt Qua Morphe Manager (Chọn Sẵn Tiếng Việt)

1. Mở **Morphe Manager** → **Sources** → **`+`** → thêm nguồn:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Tải tệp gốc **Messenger `589.0.0.118.98` (`arm64-v8a` `nodpi` `.apk`)** từ APKMirror.
3. Trong danh sách bản vá của Messenger:
   - Mở tùy chọn của bản vá **`Settings menu`** → mục **`Default settings language`** → chọn **`Tiếng Việt`** (hoặc giữ `Auto` nếu máy bạn đã đặt Tiếng Việt).
   - Chọn thêm các bản vá tùy chọn (ví dụ: *Giao diện đen tuyền AMOLED*, *Thanh điều hướng kính mờ nổi*, *Ẩn trạng thái trực tuyến*, *Chống Google Play tự cập nhật ghi đè*).
4. Nhấn **Patch** và cài đặt. Nhờ bản vá **Cài song song với ứng dụng Meta**, Messenger X0R cài mượt cùng Facebook/Instagram gốc mà không báo lỗi xung đột chữ ký.

---

## 4. Danh Sách Đầy Đủ `51` Bản Vá Messenger X0R

### Nền tảng, Tương thích & Trung tâm Cài đặt (`3` bản vá)
1. **Cài song song với ứng dụng Meta** (`Mặc định BẬT`) — Đổi tên quyền chữ ký trùng lặp để cài song song với Facebook/Instagram/Threads.
2. **Khôi phục tin cậy bản ký lại** (`Mặc định BẬT`) — Sửa lỗi màn hình trắng, thông báo đẩy FBNS và mở liên kết Threads/Instagram.
3. **Trung tâm Cài đặt `Messenger X0R`** (`Mặc định BẬT`) — Menu điều khiển 100% Tiếng Việt/English, tìm kiếm không dấu, Tạm dừng toàn bộ, Chế độ An toàn CrashGuard, Nhật ký tin nhắn, Sao lưu/Khôi phục JSON.

### Quyền riêng tư & Tàng hình (`10` bản vá)
4. **Ẩn trạng thái đã xem** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn báo đã xem ở cả chat thường và E2EE.
5. **Ẩn trạng thái đã nhận tin** (`Tùy chọn` • Bật/tắt tức thì) — Chặn gói `/t_dr_batch` an toàn sau khi xả hàng đợi.
6. **Ẩn trạng thái đang gõ** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn báo đang soạn tin ở chat thường & E2EE.
7. **Ẩn trạng thái trực tuyến (Vẫn thấy người khác)** (`Tùy chọn` • Bật/tắt tức thì) — Tắt báo online chiều gửi đi ở 4 kênh nhưng vẫn thấy chấm xanh bạn bè.
8. **Xem Tin (Story) ẩn danh** (`Mặc định BẬT` • Bật/tắt tức thì) — Xem Story không báo lượt xem.
9. **Xem lại Quicksnap & Ảnh xem 1 lần** (`Mặc định BẬT` • Bật/tắt tức thì) — Xem lại không giới hạn Quicksnap & View Once (thường + E2EE), không báo đã xem.
10. **Chống thu hồi tin nhắn** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn lệnh gỡ tin nhắn và gắn nhãn `[ĐÃ THU HỒI]` trong Nhật ký.
11. **Nhật ký tin nhắn (Cả chat tắt thông báo)** (`Mặc định BẬT` • Bật/tắt tức thì) — Lưu cục bộ 1.500 tin nhắn gần nhất, tìm kiếm không dấu ngay trong Messenger X0R.
12. **Cho phép chụp & quay màn hình không báo** (`Mặc định BẬT` • Bật/tắt tức thì) — Gỡ chặn chụp/quay trên Quicksnap, View Once & Android 14/15.
13. **Khóa riêng tư & ẩn xem trước đa nhiệm** (`Tùy chọn` • Bật/tắt tức thì) — Che nội dung chat trong màn hình đa nhiệm Android.

### Chặn Quảng cáo & Meta AI (`7` bản vá)
14. **Chặn quảng cáo trong hộp thư** (`Mặc định BẬT` • Bật/tắt tức thì)
15. **Gỡ toàn diện Meta AI** (`Mặc định BẬT` • Khởi động lại)
16. **Ẩn tóm tắt tin chưa đọc bằng AI** (`Mặc định BẬT` • Bật/tắt tức thì)
17. **Ẩn công cụ nhãn dán AI** (`Mặc định BẬT` • Khởi động lại)
18. **Ẩn khuyến mãi hộp thư & khung chat** (`Mặc định BẬT` • Khởi động lại)
19. **Ẩn quảng cáo & gợi ý doanh nghiệp** (`Mặc định BẬT` • Khởi động lại)
20. **Ẩn bảng mời dùng thử & mẹo Ghi chú** (`Mặc định BẬT` • Khởi động lại)

### Dọn dẹp Hộp thư & Thanh điều hướng (`9` bản vá)
21. **Ẩn hàng Tin & Ghi chú** (`Tùy chọn` • Khởi động lại)
22. **Ẩn thanh lọc phụ hộp thư** (`Tùy chọn` • Khởi động lại)
23. **Ẩn gợi ý kết bạn & lời mời** (`Mặc định BẬT` • Khởi động lại)
24. **Ẩn các nút & lối tắt Facebook** (`Mặc định BẬT` • Khởi động lại)
25. **Ẩn mục Danh bạ** (`Tùy chọn` • Khởi động lại)
26. **Ẩn mục Thông báo** (`Tùy chọn` • Khởi động lại)
27. **Ẩn Khoảnh khắc & huy hiệu Reels** (`Mặc định BẬT` • Khởi động lại)
28. **Ẩn mục nhãn dán Avatar** (`Tùy chọn` • Khởi động lại)
29. **Ẩn nút Tùy chỉnh & Đánh dấu đã đọc** (`Tùy chọn` • Khởi động lại)

### Ảnh, Video & Trình chọn (`7` bản vá)
30. **Gửi ảnh chất lượng gốc (Không nén)** (`Mặc định BẬT` • Bật/tắt tức thì) — Giữ ảnh JPEG gốc tới 20 MB, bảo toàn góc xoay EXIF.
31. **Gửi video chất lượng gốc** (`Mặc định BẬT` • Bật/tắt tức thì) — Không nén giảm chất lượng trong giới hạn 25 MB.
32. **Sửa lỗi không gửi được video (xHE-AAC)** (`Mặc định BẬT` • Bật/tắt tức thì) — Tự chuyển âm thanh xHE-AAC sang AAC-LC bằng MediaCodec chuẩn Android.
33. **Sửa lỗi đen màn hình video bong bóng chat** (`Mặc định BẬT` • Bật/tắt tức thì)
34. **Đổi ứng dụng Google Photos khi chọn ảnh** (`Tùy chọn` • Tùy chọn khi vá)
35. **Sửa lỗi bấm nút Google Photos không mở** (`Mặc định BẬT` • Khi vá)
36. **Lưu ảnh & video Quicksnap / Xem 1 lần** (`Mặc định BẬT` • Bật/tắt tức thì + Tự động lưu)

### Trò chuyện, Liên kết & Ghi chú (`6` bản vá)
37. **Mở liên kết bằng trình duyệt ngoài** (`Mặc định BẬT` • Bật/tắt tức thì)
38. **Chặn vuốt lên bật tin nhắn tự hủy** (`Mặc định BẬT` • Bật/tắt tức thì)
39. **Viết Ghi chú dài hơn (Tới 500 ký tự)** (`Mặc định BẬT` • Chọn nhanh 60/120/250/500 ký tự)
40. **Giữ nguyên Tin (Story) khi hết giờ** (`Tùy chọn` • Bật/tắt tức thì)
41. **Phát âm báo khi đang mở khung chat** (`Tùy chọn` • Bật/tắt tức thì)
42. **Chọn tất cả người nhận Quicksnap (1 chạm)** (`Mặc định BẬT` • Bật/tắt tức thì + tự tải trang)

### Giao diện & Trải nghiệm (`5` bản vá)
43. **Giao diện đen tuyền AMOLED (Tiết kiệm pin)** (`Tùy chọn` • Bật/tắt tức thì) — Không gây nóng máy hay hao CPU.
44. **Thanh điều hướng kính mờ nổi** (`Tùy chọn` • Bật/tắt tức thì)
45. **Bật Bong bóng chat & Chia đôi màn hình** (`Mặc định BẬT` • Khởi động lại)
46. **Giữ màn hình luôn sáng trong Messenger** (`Tùy chọn` • Bật/tắt tức thì)
47. **Đổi tên hiển thị ứng dụng** (`Tùy chọn` • Tùy chọn khi vá)

### Chặn Theo dõi & Hệ thống (`4` bản vá)
48. **Chặn gửi dữ liệu phân tích & quảng cáo** (`Mặc định BẬT` • Bật/tắt tức thì)
49. **Chặn theo dõi quảng cáo & thời gian nhìn** (`Mặc định BẬT` • Bật/tắt tức thì)
50. **Chặn đo đạc MQTT & đồng bộ mã thiết bị** (`Mặc định BẬT` • Bật/tắt tức thì)
51. **Chống Google Play tự cập nhật ghi đè** (`Tùy chọn` • Tùy chọn khi vá)
