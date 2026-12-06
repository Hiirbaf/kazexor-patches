# Messenger X0R — Hướng Dẫn Toàn Tập 100% Tiếng Việt (`96` Bản Vá Non-Root • Wave 2 Morphe Ultimate)

Tài liệu tiếng Việt đầy đủ dành cho **Messenger X0R** (`com.facebook.orca` — xác thực toàn diện trên bản `589.0.0.118.98` `arm64-v8a` `nodpi`, `versionCode 347826165`, tương thích cấu trúc tiến tiếp với `588.1.0.66.98` và các bản mới hơn mà **không** hardcode tên lớp `LX/*` hay ID MobileConfig dễ gãy).

- **100% Không Cần Root (Non-Root):** Hoạt động hoàn toàn trong sandbox ứng dụng Android chuẩn (`minSdk 28`, đạt chuẩn AnimalSniffer API 26 với `0` lỗi), không cần Magisk, KernelSU, LSPosed hay quyền root.
- **96 Bản Vá Mô-đun (`77` Mặc định BẬT + `19` Tùy chọn):** Kết hợp trọn bộ tính năng tinh hoa của toàn hệ sinh thái Morphe/ReVanced Messenger (`HushMessenger`, `De-Vanced`, `Prophet1218`, `rushiforai`, `quang-patches`, `FacebookGoodies`) cùng bộ Quicksnap/View Once độc quyền và **39 điểm gia cố bảo mật/bytecode** đã qua 2 vòng phản biện độc lập.
- **100% Tiếng Việt Thuần & Song Ngữ Tức Thì (`Tiếng Việt` / `English` / `Tự động`):**
  - Toàn bộ Trung tâm Điều khiển `Messenger X0R` (`95` tính năng + hộp thoại từ khóa ẩn, tự động trả lời, tiêu đề trang chủ, nhật ký tin nhắn, nhật ký chẩn đoán, nút nổi Quicksnap/Xem 1 lần và lối tắt màn hình chính) đều hỗ trợ **100% Tiếng Việt chuẩn tự nhiên** (`0` chữ tiếng Anh lọt khe), chuyển tức thì sang `English` hoặc `Tự động` chỉ với 1 chạm.
  - Hỗ trợ **chọn sẵn bản 100% Tiếng Việt** ngay khi vá trong Morphe Manager (`Settings menu` → **Default settings language** → **`Tiếng Việt`**) hoặc cài bản APK Tiếng Việt sẵn (`-vi`) để mở lên là Tiếng Việt 100% ngay cả khi máy đặt ngôn ngữ hệ thống tiếng Anh.

---

## 1. Cách Mở Trung Tâm Điều Khiển `Messenger X0R`

1. **Trong Cài đặt Messenger:** Mở ảnh đại diện → Cài đặt → chạm nút nổi xanh **`⚙ Messenger X0R • Cài đặt nâng cao`** góc dưới phải.
2. **Nút nổi nhanh trên màn hình Đoạn chat:** Chạm viên thuốc **`⚙ X0R`** nhỏ gọn ở góc trên phải (có thể bật/tắt trực tiếp trong cài đặt).
3. **Lối tắt màn hình chính:** Nhấn giữ biểu tượng ứng dụng Messenger → chọn **`Cài đặt Messenger X0R`**.
4. **Liên kết trực tiếp (Deep Link):** Mở `zaxor-messenger://settings` (hoạt động cả khi ứng dụng đang tắt hoàn toàn).

---

## 2. Những Tinh Hoa Nổi Bật Trong Bản Ultimate `96` Bản Vá

### Bộ Quicksnap & Ảnh/Video Xem 1 Lần (`View Once`) Độc Quyền
- **Xem lại không giới hạn & Chống báo đã xem:** Chặn toàn bộ luồng báo đã xem/hết hạn trên Quicksnap (cục bộ + `WorkManager` + GraphQL `FBQuicksnapMarkSeenMutation`) và Ảnh/Video xem 1 lần (chat thường, GraphQL `UpdateEphemeralMediaStateMutation`/`ExecuteEphemeralMediaAction`, và E2EE MSYS).
- **Lưu ảnh & video không cần root (`MediaStore`):** Nút nổi **`💾 Lưu`** kéo thả trên Quicksnap & Xem 1 lần + mở khóa nút **Lưu / Chuyển tiếp** gốc ở E2EE + tùy chọn **`Tự động lưu Quicksnap khi mở xem`** chống lưu trùng. Lưu thẳng vào `Pictures/MessengerX0R/` và `Movies/MessengerX0R/`.
- **Gửi Quicksnap cho tất cả bạn bè trong 1 chạm (`✓ Chọn tất cả` ↔ `✕ Bỏ chọn`):** Hoạt động trong cả màn chọn người nhận lẫn chỉnh sửa danh sách, tự động nạp thêm trang bạn bè và tôn trọng chế độ tìm kiếm.
- **Chụp & quay màn hình không báo:** Gỡ `FLAG_SECURE` an toàn nhánh nhảy, chặn báo cáo `SCREENSHOT` và chặn cảm biến Android 14/15 (`registerScreenCaptureCallback` / `addScreenRecordingCallback`), đi kèm **khiên chống xung đột tự động** với `Khóa riêng tư & ẩn xem trước đa nhiệm`.

### Bộ Wave 2 Tinh Hoa Hệ Sinh Thái Morphe (`+45` Bản Vá Mới & `3` Nâng Cấp Lõi)
- **Tần số quét màn hình (`60Hz` / `90Hz` / `120Hz` / `Tối đa`) & Hiệu ứng mượt iOS:** Ép màn hình chạy đúng tần số quét bạn chọn, làm mờ nền GPU (`RenderEffect`) phía sau menu nhấn giữ (Android 12+), hiệu ứng trượt ngang khi mở/đóng đoạn chat, viền vòng Tin mảnh (`40%`/`55%`/`75%`), xoay ngang màn hình, dùng Emoji gốc hệ thống và đổi tiêu đề Trang chủ tùy chỉnh.
- **Tự động trả lời (hỗ trợ cả E2EE) & Lọc từ khóa ẩn tin nhắn:** Tự động hồi âm theo từ khóa hoặc mọi tin đến qua `RemoteInput` thông báo (chống vòng lặp & có giãn cách tùy chỉnh); che tin chứa từ khóa nhạy cảm thành `[đã ẩn]` ngay trên máy.
- **Lưu mọi Tin (Story) & Tự động lưu Tin nhắn thoại:** Bổ sung nút **Lưu** gốc vào menu `⋮` trên mọi Story ảnh/video của bạn bè; tự động lưu tin nhắn thoại bạn bấm nghe vào `Recordings/Messenger` (chống lưu trùng theo SHA-256).
- **Đánh dấu đã đọc cục bộ không báo Đã xem & Xem trước đoạn chat khi nhấn giữ:** Xóa in đậm/số đếm chưa đọc ngay trên máy mà không gửi Seen lên Meta; nhấn giữ đoạn chat để đọc trộm trong khung xem trước cao `65%` có hỗ trợ cuộn.
- **Khiên chống bấm nhầm & Bảo vệ quyền riêng tư nâng cao:** Hỏi xác nhận trước khi gọi hoặc ẩn hẳn nút gọi; hỏi xác nhận trước khi nhắn người lạ; cuộc gọi đến im lặng không bật đè màn hình; chặn quét Wi-Fi/Bluetooth/vị trí nền; nhận thông báo từ người bị hạn chế; hiện lại mã khôi phục E2EE 40 ký tự; bỏ qua vòng lặp Passkey trên bản ký lại; giữ bản sao đổi tên gói (`Clone Compat`) chạy mượt.
- **3 Nâng cấp lõi:** Chế độ Bong bóng nổi 3 chiều (`Bong bóng chat` / `Bong bóng Android` / `Mặc định gốc`), gỡ cả gợi ý `@Meta AI` trong khung soạn tin không gây lỗi xác thực ART, và thu gọn sạch khoảng trắng thừa khi ẩn hàng Tin & Ghi chú.

---

## 3. Cách Cài Đặt Qua Morphe Manager (Chọn Sẵn Tiếng Việt)

1. Mở **Morphe Manager** → **Sources** → **`+`** → thêm nguồn:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Tải tệp gốc **Messenger `589.0.0.118.98` (`arm64-v8a` `nodpi` `.apk`)** từ APKMirror.
3. Trong danh sách bản vá của Messenger:
   - Mở tùy chọn của bản vá **`Settings menu`** → mục **`Default settings language`** → chọn **`Tiếng Việt`** (hoặc giữ `Auto` nếu máy bạn đã đặt Tiếng Việt).
   - Chọn thêm các bản vá tùy chọn bạn thích (ví dụ: *Giao diện đen tuyền AMOLED*, *Thanh điều hướng kính mờ nổi*, *Ẩn trạng thái trực tuyến*, *Chống Google Play tự cập nhật ghi đè*, *Đổi biểu tượng ứng dụng tối giản*).
   - Với `77` bản vá mặc định BẬT, các tính năng chuyên sâu đều có công tắc bật/tắt tức thì ngay trong trung tâm **`Messenger X0R`** mà không cần vá lại APK.
4. Nhấn **Patch** và cài đặt. Nhờ bản vá **Cài song song với ứng dụng Meta**, Messenger X0R cài mượt cùng Facebook/Instagram/Threads gốc mà không báo lỗi xung đột chữ ký.

---

## 4. Danh Sách Đầy Đủ `96` Bản Vá Messenger X0R (`77` Mặc Định BẬT • `19` Tùy Chọn)

### 1. Nền tảng, Tương thích & Trung tâm Cài đặt (`6` bản vá)
1. **Cài song song với ứng dụng Meta** (`Mặc định BẬT`) — Đổi tên quyền chữ ký trùng lặp để cài song song với Facebook/Instagram/Threads.
2. **Khôi phục tin cậy bản ký lại** (`Mặc định BẬT`) — Sửa lỗi màn hình trắng, thông báo đẩy FBNS và mở liên kết Threads/Instagram.
3. **Bỏ qua đăng nhập Passkey** (`Mặc định BẬT` • Bật/tắt tức thì) — Tránh vòng lặp xác thực Passkey trên bản ký lại, chuyển sang mật khẩu/duyệt thiết bị.
4. **Giữ thông báo bật lên của đoạn chat** (`Mặc định BẬT` • Bật/tắt tức thì) — Ngăn Messenger tự hạ mức ưu tiên kênh thông báo tin nhắn xuống im lặng.
5. **Giữ bản sao đổi tên gói chạy ổn định** (`Mặc định BẬT`) — Sửa đường dẫn sao lưu mã hóa, tệp TAM và bộ lọc đẩy cho bản sao đổi tên gói.
6. **Trung tâm Cài đặt `Messenger X0R`** (`Mặc định BẬT`) — Menu 100% Tiếng Việt/English, tìm kiếm không dấu, Tạm dừng toàn bộ, CrashGuard, Nhật ký tin nhắn, Sao lưu/Khôi phục JSON, hộp thoại cấu hình Wave 2.

### 2. Quyền riêng tư & Tàng hình (`21` bản vá)
7. **Ẩn trạng thái đã xem** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn báo đã xem ở cả chat thường và E2EE.
8. **Ẩn trạng thái đã nhận tin** (`Tùy chọn` • Bật/tắt tức thì) — Chặn gói `/t_dr_batch` an toàn sau khi xả hàng đợi.
9. **Ẩn trạng thái đang gõ** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn báo đang soạn tin ở chat thường & E2EE.
10. **Ẩn trạng thái trực tuyến (Vẫn thấy người khác)** (`Tùy chọn` • Bật/tắt tức thì) — Tắt báo online chiều gửi đi ở 4 kênh nhưng vẫn thấy chấm xanh bạn bè.
11. **Xem Tin (Story) ẩn danh** (`Mặc định BẬT` • Bật/tắt tức thì) — Xem Story không báo lượt xem.
12. **Xem lại Quicksnap & Ảnh xem 1 lần** (`Mặc định BẬT` • Bật/tắt tức thì) — Xem lại không giới hạn Quicksnap & View Once (thường + E2EE), không báo đã xem.
13. **Chống thu hồi tin nhắn** (`Mặc định BẬT` • Bật/tắt tức thì) — Chặn lệnh gỡ tin nhắn và gắn nhãn `[ĐÃ THU HỒI]` trong Nhật ký.
14. **Nhật ký tin nhắn (Cả chat tắt thông báo)** (`Mặc định BẬT` • Bật/tắt tức thì) — Lưu cục bộ 1.500 tin nhắn gần nhất, tìm kiếm không dấu ngay trong Messenger X0R.
15. **Cho phép chụp & quay màn hình không báo** (`Mặc định BẬT` • Bật/tắt tức thì) — Gỡ chặn chụp/quay trên Quicksnap, View Once & Android 14/15.
16. **Khóa riêng tư & ẩn xem trước đa nhiệm** (`Tùy chọn` • Bật/tắt tức thì) — Che nội dung chat trong màn hình đa nhiệm Android (tự phối hợp tránh xung đột với Cho phép chụp).
17. **Chặn mở đoạn chat với Meta AI** (`Mặc định BẬT` • Bật/tắt tức thì) — Ngăn mở khung chat riêng với Meta AI và bot AI.
18. **Chặn quét Wi-Fi, Bluetooth & vị trí xung quanh** (`Mặc định BẬT` • Bật/tắt tức thì) — Dừng quét nền và ẩn tên/địa chỉ Wi-Fi (trừ cuộc gọi WebRTC).
19. **Cuộc gọi đến im lặng** (`Mặc định BẬT` • Bật/tắt tức thì) — Tắt chuông/rung/màn hình bật đè, giữ gọn nút Nghe/Từ chối trên thanh thông báo.
20. **Thông báo cho đoạn chat bị hạn chế** (`Mặc định BẬT` • Bật/tắt tức thì) — Vẫn nhận thông báo từ người bị hạn chế mà họ không thấy online/đã xem.
21. **Ẩn ảnh đại diện trong danh sách Chặn** (`Mặc định BẬT` • Bật/tắt tức thì) — Chỉ hiện tên và nút Bỏ chặn trong danh sách tài khoản đã chặn.
22. **Hiện mã khôi phục E2EE 40 ký tự** (`Mặc định BẬT` • Bật/tắt tức thì) — Luôn hiện tùy chọn tạo mã khôi phục 40 ký tự trong Bộ nhớ tin nhắn mã hóa.
23. **Ẩn tin nhắn chứa từ khóa tùy chọn** (`Mặc định BẬT` • Bật/tắt tức thì) — Che nội dung tin chứa từ khóa thành `[đã ẩn]` và tắt thông báo tương ứng.
24. **Hỏi xác nhận trước khi nhắn người lạ** (`Mặc định BẬT` • Bật/tắt tức thì) — Giữ lần bấm Gửi đầu tiên với người chưa kết bạn (bấm lại trong 5 giây để xác nhận).
25. **Ẩn nút gọi thoại & video** (`Mặc định BẬT` • Bật/tắt tức thì) — Gỡ nút gọi khỏi tiêu đề đoạn chat, chat doanh nghiệp và màn tạo tin mới.
26. **Hỏi xác nhận trước khi gọi** (`Mặc định BẬT` • Bật/tắt tức thì) — Hiện hộp thoại xác nhận trước khi đổ chuông tránh bấm nhầm.
27. **Đánh dấu đã đọc cục bộ (không báo Đã xem)** (`Mặc định BẬT` • Bật/tắt tức thì) — Xóa in đậm và số chưa đọc ngay trên máy mà không báo Seen lên Meta.

### 3. Chặn Quảng cáo & Meta AI (`7` bản vá)
28. **Chặn quảng cáo trong hộp thư** (`Mặc định BẬT` • Bật/tắt tức thì) — Lọc sạch dòng quảng cáo `AdContextData` ngay trong danh sách chat.
29. **Gỡ toàn diện Meta AI** (`Mặc định BẬT` • Khởi động lại) — Ẩn nút nổi AI, mục AI/MUSE, nút thanh công cụ, gợi ý `@Meta AI` và toàn bộ cờ cấu hình Meta AI.
30. **Ẩn tóm tắt tin chưa đọc bằng AI** (`Mặc định BẬT` • Bật/tắt tức thì)
31. **Ẩn công cụ nhãn dán AI** (`Mặc định BẬT` • Khởi động lại)
32. **Ẩn khuyến mãi hộp thư & khung chat** (`Mặc định BẬT` • Khởi động lại)
33. **Ẩn quảng cáo & gợi ý doanh nghiệp** (`Mặc định BẬT` • Khởi động lại)
34. **Ẩn bảng mời dùng thử & mẹo Ghi chú** (`Mặc định BẬT` • Khởi động lại)

### 4. Dọn dẹp Hộp thư & Thanh điều hướng (`18` bản vá)
35. **Ẩn hàng Tin & Ghi chú** (`Tùy chọn` • Khởi động lại) — Ẩn hàng Tin/Ghi chú và thu gọn sạch khoảng trống đầu danh sách.
36. **Ẩn thanh lọc phụ hộp thư** (`Tùy chọn` • Khởi động lại)
37. **Ẩn gợi ý kết bạn & lời mời** (`Mặc định BẬT` • Khởi động lại)
38. **Ẩn các nút & lối tắt Facebook** (`Mặc định BẬT` • Khởi động lại)
39. **Ẩn mục Danh bạ** (`Tùy chọn` • Khởi động lại)
40. **Ẩn mục Thông báo** (`Tùy chọn` • Khởi động lại)
41. **Ẩn Khoảnh khắc & huy hiệu Reels** (`Mặc định BẬT` • Khởi động lại)
42. **Ẩn mục nhãn dán Avatar** (`Tùy chọn` • Khởi động lại)
43. **Ẩn nút Tùy chỉnh & Đánh dấu đã đọc** (`Tùy chọn` • Khởi động lại)
44. **Ẩn thẻ gợi ý ảnh vừa chụp** (`Mặc định BẬT` • Bật/tắt tức thì) — Tắt thẻ gợi ý ảnh/ảnh chụp màn hình vừa chụp phía trên ô soạn tin.
45. **Ẩn nút nổi + Instants** (`Mặc định BẬT` • Bật/tắt tức thì) — Gỡ nút `+` trượt ở cạnh phải hộp thư và dưới bong bóng chat.
46. **Ẩn ô Tạo tin ở đầu hàng Tin** (`Mặc định BẬT` • Bật/tắt tức thì)
47. **Ẩn trò chơi trong cuộc gọi video** (`Mặc định BẬT` • Bật/tắt tức thì)
48. **Ẩn nút Soạn tin nhắn mới** (`Mặc định BẬT` • Bật/tắt tức thì)
49. **Ẩn nút Xem trang cá nhân trong chat trống** (`Mặc định BẬT` • Bật/tắt tức thì)
50. **Ẩn gợi ý, Reels gần đây & người lạ trong Tìm kiếm** (`Mặc định BẬT` • Bật/tắt tức thì)
51. **Giữ thanh tìm kiếm dạng dài** (`Mặc định BẬT` • Khởi động lại) — Không cho thu gọn thanh tìm kiếm thành biểu tượng nhỏ.
52. **Giữ bảng Emoji cũ & khóa tìm kiếm Emoji** (`Mặc định BẬT` • Khởi động lại) — Giữ khay Emoji cổ điển và không tự nhảy sang tìm Sticker.

### 5. Ảnh, Video & Trình chọn (`12` bản vá)
53. **Gửi ảnh chất lượng gốc (Không nén)** (`Mặc định BẬT` • Bật/tắt tức thì) — Giữ ảnh JPEG gốc tới 20 MB, bảo toàn góc xoay EXIF.
54. **Gửi video chất lượng gốc** (`Mặc định BẬT` • Bật/tắt tức thì) — Không nén giảm chất lượng trong giới hạn 25 MB.
55. **Sửa lỗi không gửi được video (xHE-AAC)** (`Mặc định BẬT` • Bật/tắt tức thì) — Tự chuyển âm thanh xHE-AAC sang AAC-LC bằng MediaCodec chuẩn Android.
56. **Sửa lỗi đen màn hình video bong bóng chat** (`Mặc định BẬT` • Bật/tắt tức thì)
57. **Đổi ứng dụng Google Photos khi chọn ảnh** (`Tùy chọn` • Tùy chọn khi vá)
58. **Sửa lỗi bấm nút Google Photos không mở** (`Mặc định BẬT` • Khi vá)
59. **Lưu ảnh & video Quicksnap / Xem 1 lần** (`Mặc định BẬT` • Bật/tắt tức thì + Tự động lưu)
60. **Lưu mọi Tin (Story) của người khác** (`Mặc định BẬT` • Bật/tắt tức thì) — Mở nút Lưu gốc trong menu `⋮` của Story ảnh/video bạn bè.
61. **Lưu tin nhắn thoại khi phát** (`Mặc định BẬT` • Bật/tắt tức thì) — Tự động lưu tin nhắn thoại đã nghe vào `Recordings/Messenger` (chống trùng).
62. **Bật tùy chọn Xem 1 lần ở mọi đoạn chat** (`Mặc định BẬT` • Bật/tắt tức thì) — Mở nút Xem 1 lần trong khay chọn ảnh kể cả trong nhóm chat.
63. **Dán ảnh vào trình chỉnh sửa trước khi gửi** (`Mặc định BẬT` • Bật/tắt tức thì) — Xem trước/viết chú thích cho ảnh dán từ clipboard thay vì gửi ngay.
64. **Tùy chỉnh âm thanh trò chuyện & thông báo** (`Tùy chọn` • Bật/tắt tức thì) — Thay âm thanh gửi/nhận/trong ứng dụng bằng tệp âm thanh riêng.

### 6. Trò chuyện, Liên kết & Ghi chú (`11` bản vá)
65. **Mở liên kết bằng trình duyệt ngoài** (`Mặc định BẬT` • Bật/tắt tức thì)
66. **Chặn vuốt lên bật tin nhắn tự hủy** (`Mặc định BẬT` • Bật/tắt tức thì)
67. **Viết Ghi chú dài hơn (Tới 500 ký tự)** (`Mặc định BẬT` • Chọn nhanh 60/120/250/500 ký tự)
68. **Giữ nguyên Tin (Story) khi hết giờ** (`Tùy chọn` • Bật/tắt tức thì)
69. **Phát âm báo khi đang mở khung chat** (`Tùy chọn` • Bật/tắt tức thì)
70. **Chọn tất cả người nhận Quicksnap (1 chạm)** (`Mặc định BẬT` • Bật/tắt tức thì + tự tải trang)
71. **Hiện trạng thái đang nhập ngoài danh sách chat** (`Mặc định BẬT` • Khởi động lại)
72. **Xem trước đoạn chat khi nhấn giữ (khung lớn)** (`Mặc định BẬT` • Khởi động lại) — Khung xem trước đọc trộm cao `65%`, hỗ trợ vuốt cuộn.
73. **Chữ đậm & chữ nghiêng trong khung chat** (`Mặc định BẬT` • Bật/tắt tức thì) — Thêm nút **Đậm** / **Nghiêng** Unicode vào thanh chọn văn bản.
74. **Tự động trả lời tin nhắn (hỗ trợ cả E2EE)** (`Mặc định BẬT` • Bật/tắt tức thì) — Cấu hình từ khóa, câu trả lời và giãn cách chống vòng lặp.
75. **Ẩn mục Tin của bạn khi chia sẻ từ ứng dụng khác** (`Mặc định BẬT` • Bật/tắt tức thì) — Tránh đăng nhầm lên Story khi chia sẻ từ app khác.

### 7. Giao diện & Trải nghiệm (`17` bản vá)
76. **Giao diện đen tuyền AMOLED (Tiết kiệm pin)** (`Tùy chọn` • Bật/tắt tức thì) — Phủ `#000000` ở tầng cửa sổ, `0%` CPU thừa.
77. **Thanh điều hướng kính mờ nổi** (`Tùy chọn` • Bật/tắt tức thì)
78. **Bật Bong bóng chat & Chia đôi màn hình** (`Mặc định BẬT` • Chọn 3 chế độ: `Bong bóng chat` / `Bong bóng Android` / `Mặc định gốc`)
79. **Giữ màn hình luôn sáng trong Messenger** (`Tùy chọn` • Bật/tắt tức thì)
80. **Đổi tên hiển thị ứng dụng** (`Tùy chọn` • Tùy chọn khi vá)
81. **Ẩn mục Tin ở thanh điều hướng dưới** (`Mặc định BẬT` • Khởi động lại)
82. **Khôi phục các mục bị ẩn (Menu / Cài đặt / Instants)** (`Mặc định BẬT` • Khởi động lại) — Chọn từng mục muốn bật lại ngay trong Messenger X0R.
83. **Ẩn chữ dưới biểu tượng thanh điều hướng** (`Mặc định BẬT` • Khởi động lại)
84. **Ẩn chấm đỏ & số đếm trên thanh điều hướng** (`Mặc định BẬT` • Khởi động lại)
85. **Dùng bộ Emoji gốc của điện thoại** (`Mặc định BẬT` • Khởi động lại) — Giữ nguyên nút Thích, đổi bộ Emoji sang phông hệ thống.
86. **Cho phép xoay ngang màn hình** (`Mặc định BẬT` • Khởi động lại) — Tuân theo cài đặt tự động xoay của điện thoại.
87. **Tùy chỉnh tần số quét màn hình (60/90/120Hz)** (`Mặc định BẬT` • Chọn nhanh `Tối đa` / `120Hz` / `90Hz` / `60Hz` / `Mặc định`)
88. **Làm mờ nền phía sau menu (Android 12+)** (`Mặc định BẬT` • Bật/tắt tức thì) — Hiệu ứng làm mờ kính GPU `RenderEffect` kiểu iOS.
89. **Hiệu ứng trượt ngang khi mở/đóng đoạn chat** (`Mặc định BẬT` • Bật/tắt tức thì)
90. **Viền vòng Tin mảnh gọn** (`Mặc định BẬT` • Chọn nhanh `40%` / `55%` / `75%`)
91. **Tùy chỉnh tiêu đề Trang chủ** (`Mặc định BẬT` • Hộp thoại nhập chữ & căn giữa)
92. **Đổi biểu tượng ứng dụng tối giản** (`Tùy chọn` • Tùy chọn khi vá: Trắng trên nền đen / Đen trên nền trắng)

### 8. Chặn Theo dõi & Hệ thống (`4` bản vá)
93. **Chặn gửi dữ liệu phân tích & quảng cáo** (`Mặc định BẬT` • Bật/tắt tức thì)
94. **Chặn theo dõi quảng cáo & thời gian nhìn** (`Mặc định BẬT` • Bật/tắt tức thì)
95. **Chặn đo đạc MQTT & đồng bộ mã thiết bị** (`Mặc định BẬT` • Bật/tắt tức thì)
96. **Chống Google Play tự cập nhật ghi đè** (`Tùy chọn` • Tùy chọn khi vá)
