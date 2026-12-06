# Threads X0R — Hướng Dẫn Toàn Tập 100% Tiếng Việt (`58` Bản Vá Non-Root • `457.0.0.57.74`)

Tài liệu tiếng Việt đầy đủ cho **Threads X0R** (`com.instagram.barcelona` `457.0.0.57.74`, xác thực trên cả bản chính `arm64-v8a` `512708498` lẫn `x86_64` `512708510`, tương thích hoàn toàn **100% không cần root**).

- **100% Không Cần Root (Non-Root):** Hoạt động hoàn toàn trong sandbox chuẩn Android (`minSdk 28`, đạt chuẩn AnimalSniffer API 26 với `0` lỗi), không cần Magisk, KernelSU hay LSPosed.
- **58 Bản Vá Mô-đun (`51` Mặc định BẬT + `7` Tùy chọn):** Kế thừa toàn bộ 34 bản vá từ `HushThreads`, 6 bản vá từ `Zeldris`, 4 bản vá từ `Chiggi` và **bổ sung 24 bản vá độc quyền Threads X0R** (DM Ghost Mode, Bộ lọc bài viết toàn diện, Chặn Meta AI, Mở Spoiler tự động, Tắt lặp video, Đổi tên miền chia sẻ `vxthreads.net`, Ẩn tích xanh chỉ trên UI, 6 bảng màu tối OLED, 9 màu nhấn + Material You, Khóa ứng dụng Sinh trắc học & mã PIN SHA-256, Proxy riêng cho app, Khóa 120Hz/90Hz, Tắt chói HDR, Phủ tối dịu mắt OLED ban đêm, Phóng cỡ chữ độc lập, Chặn rung, Xoay ngang chia đôi màn hình, Bấm Back 2 lần thoát, Gỡ 8 quyền xâm phạm quyền riêng tư...).
- **Giao Diện 100% Tiếng Việt Thuần (`537` chuỗi dịch chuẩn xác):** Tự động nhận diện tiếng Việt theo máy hoặc chuyển đổi trực tiếp **12 ngôn ngữ** ngay trong mục *Tạm dừng, sao lưu và chẩn đoán → Ngôn ngữ cài đặt* mà không ảnh hưởng ngôn ngữ hệ thống.

---

## 1. Cách Mở Cài Đặt `Threads X0R`

1. **Trong Cài đặt Threads:** Mở Trang cá nhân → Menu → Cài đặt → chọn mục **`Threads X0R`** ngay phía trên *Cài đặt khác*.
2. **Nhấn giữ logo Threads:** Nhấn giữ biểu tượng Threads trên đầu bảng tin để mở thẳng bảng điều khiển.
3. **Lối tắt màn hình chính:** Nhấn giữ biểu tượng ứng dụng Threads → chọn **`Threads X0R`**.
4. **Liên kết nhanh (Deep Link):** Mở `zaxor-threads://settings` (hoạt động cả khi ứng dụng vừa khởi động lạnh).

---

## 2. Nhóm Tính Năng Nổi Bật (`58` Bản Vá)

### A. Quyền Riêng Tư & Tàng Hình DM (`10` bản vá)
- **DM Ghost Mode — Ẩn trạng thái đã xem (3 lớp):** Chặn đồng thời mutation Slide `BcnMarkThreadReadMutationProcessor`, trạng thái đang mở cuộc trò chuyện `BcnMarkUserActiveInThreadProcessor` và yêu cầu Direct `mark_thread_seen-`.
- **DM Ghost Mode — Ẩn trạng thái đang gõ:** Chặn `BcnPublishTypingIndicatorEventMutation` để đối phương không thấy bạn đang nhập tin nhắn.
- **Tắt phân tích & theo dõi (`Disable analytics`):** Chặn tải dữ liệu đo đạc trên cả 3 kênh `PIGEON`, `DEFAULT` và `MQTT`.
- **Tắt phát hiện chụp màn hình (`Disable screenshot detection`):** Chặn cảm biến chụp/quay màn hình Android 14+.
- **Làm sạch liên kết chia sẻ (`Sanitize sharing links`):** Xóa sạch tham số theo dõi `xmt`, `slof`, `igsh`.
- **Gỡ ID quảng cáo (`Remove the advertising ID`)** & **Giả lập vùng SIM (`Spoof SIM region`)**.
- **Gỡ 8 quyền xâm phạm (`Remove invasive permissions`, tùy chọn):** Gỡ danh bạ, trạng thái điện thoại, gọi điện, vị trí chính xác/gần đúng/media và quyền phát hiện chụp/quay màn hình ngay từ Manifest.

### B. Bảo Mật & Mạng Riêng (`5` bản vá)
- **Khóa ứng dụng Sinh trắc học & Mã PIN (`App lock`):** Dùng cảm biến vân tay/khuôn mặt (`BiometricPrompt`) hoặc mã PIN 4–8 số băm muối cục bộ SHA-256, hẹn giờ tự khóa sau 0 giây / 15 giây / 1 phút / 5 phút.
- **Lá chắn riêng tư màn hình (`Recents & screenshot privacy shield`):** Bật `FLAG_SECURE` và chặn chụp thu nhỏ trong đa nhiệm Android 13+.
- **Cho phép chụp màn hình mọi nơi (`Allow screenshots everywhere`):** Tự động nhường quyền nếu Khóa ứng dụng hoặc Lá chắn riêng tư đang bật để không bao giờ xung đột.
- **Proxy HTTP riêng cho ứng dụng (`Per-app HTTP proxy`):** Định tuyến lưu lượng riêng của Threads qua proxy tùy chọn (mật khẩu tự động ẩn khi sao lưu hoặc xuất nhật ký).
- **Tin cậy chứng chỉ người dùng (`Trust user-added certificates`, tùy chọn).**

### C. Bảng Tin, Bình Luận & Bài Viết (`15` bản vá)
- **Ẩn quảng cáo**, **Ẩn tài khoản gợi ý**, **Ẩn thẻ xu hướng & quảng bá**, **Ẩn gợi ý sở thích**, **Ẩn bong bóng bài viết ẩn danh**, **Ẩn gợi ý Meta AI**.
- **Bộ lọc bài viết bảng tin (`Filter feed posts`):** Lọc ngay trên máy theo từ khóa, `#hashtag`, `@username`, `/regex/` kèm 6 công tắc nhanh (Ẩn đăng lại, Ẩn trích dẫn, Ẩn bài có liên kết ngoài, Ẩn bài gắn nhãn AI, Ẩn bài tự hủy, Ẩn tài khoản tích xanh).
- **Lọc bình luận rác (`Filter comments`)**, **Tự động mở văn bản spoiler (`Auto-reveal spoiler text`)**, **Chặn tự làm mới bảng tin khi quay lại**, **Tắt tự động phát video**, **Tắt lặp lại video**, **Ẩn từng nút tương tác** (Thích/Bình luận/Đăng lại/Chia sẻ/Lưu), **Hiển thị giờ đăng chính xác**, **Mở liên kết ngoài trình duyệt**, và **Tên miền chia sẻ tùy chỉnh** (`vxthreads.net`, `fixthreads.net` hoặc tên miền riêng).

### D. Đa Phương Tiện & Tải Xuống (`3` bản vá)
- **Lưu ảnh, video & bộ ảnh carousel (`Save photos and videos`):** Không cần root, có chọn chất lượng, thư mục lưu và mẫu đặt tên tệp.
- **Xem ảnh đại diện kích thước gốc (`Full size profile pictures`)** & **Chất lượng ảnh tối đa (`Max image quality`)**.

### E. Màn Hình & Giao Diện Cao Cấp (`17` bản vá)
- **Khóa tần số quét cao (`120Hz / 90Hz / 60Hz / Tối đa`)**, **Tắt tăng sáng HDR gây chói**, **Bộ lọc tối dịu mắt OLED & ánh sáng ấm ban đêm**, **Giữ màn hình luôn sáng**, **Cho phép xoay ngang & chia đôi màn hình**, **Tắt phản hồi rung**.
- **Chế độ đen tuyền AMOLED** + **6 bảng màu tối tinh chọn** (*AMOLED Đen Tuyền, Catppuccin Mocha, Nord Polar, Tokyo Night, Midnight Ocean, Dracula*).
- **9 màu nhấn tùy chỉnh + Material You (Android 12+)** áp dụng trực tiếp vào Cài đặt Threads X0R, Thanh tab nổi và Khóa ứng dụng.
- **Tỷ lệ cỡ chữ UI độc lập (`80%–135%`)**, **Phông chữ tùy chỉnh (`.ttf`/`.otf`)**, **Thanh tab nổi**, **Ẩn tích xanh (chỉ giao diện UI)**, **Ẩn chấm đỏ Hoạt động / nút Instagram / nút Tạo nhóm**, **Tắt vuốt sang Tìm kiếm**, **Bấm Back 2 lần để thoát**, và **Logo tiêu đề Threads X0R**.

### F. Đóng Gói & Cài Song Song (`5` bản vá tùy chọn)
- **Đổi tên gói ứng dụng** (cài song song độc lập ví dụ `com.instagram.barcelona.zaxor`), **Đổi tên ứng dụng**, **Biểu tượng tùy chỉnh**, **Nâng mã phiên bản (`2147483647`) chống Google Play tự ghi đè**, và **Ẩn khỏi bảng chia sẻ Android**.

### G. Tiện Ích Tích Hợp Trong Trung Tâm Cài Đặt
- **Tạm dừng toàn bộ (Master Pause) & CrashGuard Safe Mode** (tự chuyển sang an toàn nếu gặp 3 lần sập liên tiếp trong 60 giây đầu).
- **Sao lưu & Khôi phục JSON** (tự động loại trừ dữ liệu nhạy cảm như mã PIN và mật khẩu proxy).
- **Thống kê lọc & quyền riêng tư cục bộ theo phiên**, **Dọn bộ nhớ đệm đa phương tiện an toàn** (chỉ dọn thư mục cache, giữ nguyên 100% tài khoản đăng nhập), và **Chuyển đổi 12 ngôn ngữ tức thì**.
