# KazeXor Patches

[Tiếng Việt](#vi) · [English](#en) · [Danh sách bản vá (`PATCHES.md`)](PATCHES.md) · [Releases](https://github.com/k4z3x0r/kazexor-patches/releases)

Bộ bản vá mã nguồn mở đa ứng dụng (100% Non-Root) dành cho Android, tương thích với **Morphe** — hiện hỗ trợ **6 ứng dụng** gồm **Locket Widget**, **Zalo**, **Google Maps**, **SoundCloud**, **Netflix** và **Messenger**, tất cả đều tích hợp menu cài đặt song ngữ trực tiếp trong ứng dụng.

<a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

<!-- PATCHES_START -->
> **[v1.20.0](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.20.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**410 patches** across **6 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.google.android.apps.maps" width="24" height="24" align="absmiddle" alt=""> [**Google Maps**](PATCHES.md#google-maps-comgoogleandroidappsmaps) | 64 | `26.47.00.1022347503` | [`com.google.android.apps.maps`](https://play.google.com/store/apps/details?id=com.google.android.apps.maps) |
| 2 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 103 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 3 | <img src="https://publicmetadata.co.uk/com.facebook.orca" width="24" height="24" align="absmiddle" alt=""> [**Messenger**](PATCHES.md#messenger-comfacebookorca) | 51 | `589.0.0.118.98`, `588.1.0.66.98` | [`com.facebook.orca`](https://play.google.com/store/apps/details?id=com.facebook.orca) |
| 4 | <img src="https://publicmetadata.co.uk/com.netflix.mediaclient" width="24" height="24" align="absmiddle" alt=""> [**Netflix**](PATCHES.md#netflix-comnetflixmediaclient) | 45 | `9.95.0 build 3 74918`, `9.94.0 build 2 74816`, `9.93.0 build 8 74808`, `9.92.0 build 9 74772` | [`com.netflix.mediaclient`](https://play.google.com/store/apps/details?id=com.netflix.mediaclient) |
| 5 | <img src="https://publicmetadata.co.uk/com.soundcloud.android" width="24" height="24" align="absmiddle" alt=""> [**SoundCloud**](PATCHES.md#soundcloud-comsoundcloudandroid) | 40 | `2026.12.03-release`, `2026.11.20-release`, `2026.11.02-release` | [`com.soundcloud.android`](https://play.google.com/store/apps/details?id=com.soundcloud.android) |
| 6 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 107 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
<!-- PATCHES_END -->

---

<a id="vi"></a>

## Tiếng Việt

**KazeXor Patches** tập trung vào trải nghiệm sạch, bảo mật quyền riêng tư, tối ưu hiệu năng và tùy biến sâu cho các ứng dụng Android trên nền tảng **Morphe**. Cả 6 ứng dụng đều đi kèm màn hình cài đặt song ngữ (**Tiếng Việt / English**) tích hợp trực tiếp trong app — cho phép bật/tắt phần lớn tính năng trực tiếp, tìm kiếm không dấu, tạm dừng tổng (`Master Pause`) và sao lưu/khôi phục JSON mà không cần vá lại APK.

### Cài đặt qua Morphe Manager

1. Nhấn nút **Add to Morphe** ở đầu trang, hoặc vào **Morphe Manager → Sources → `+`** và thêm thủ công:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Sử dụng đúng tệp cài đặt gốc (Google Play / APKMirror) theo bảng dưới đây rồi tiến hành vá:

| Ứng dụng | Thương hiệu cài đặt | Package | Phiên bản khuyến nghị | Định dạng gói |
| :--- | :--- | :--- | :--- | :--- |
| **Locket Widget** | `Locket X0R` | `com.locket.Locket` | `1.247.3` (`636`), `1.247.1` | Universal `.apkm` |
| **Zalo** | `Zalo X0R` | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Google Maps** | `Zaxor Maps` | `com.google.android.apps.maps` | `26.47.00.1022347503` (`1068892333`) | `arm64-v8a` split `.xapk` / `.apkm` |
| **SoundCloud** | `SoundCloud X0R` | `com.soundcloud.android` | `2026.12.03-release`, `2026.11.20`, `2026.11.02` | Universal `.apkm` |
| **Netflix** | `Netflix X0R` | `com.netflix.mediaclient` | `9.95.0` (`74918`), `9.94.0`, `9.93.0`, `9.92.0` | Universal `.apkm` |
| **Messenger** | `Messenger X0R` | `com.facebook.orca` | `589.0.0.118.98` (`347826165`), `588.1.0.66.98` | `arm64-v8a` `.apk` (`nodpi`) |

### Locket Widget (103 bản vá)

Xem báo cáo kỹ thuật tại [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md):
- **Cài đặt, Sao lưu & Chẩn đoán (`Locket X0R`):** Bottom sheet phong cách Locket song ngữ tức thì, tìm kiếm không dấu, **Master Pause**, sao lưu/khôi phục JSON, trình dọn bộ nhớ đệm (`Cache Manager`), **Locket Wrapped & Thống kê ngoại tuyến** (Top 10 bạn thân, chuỗi ngày, khung giờ đỉnh & xuất thẻ `1080×1080`), **Lịch Ký Ức Heatmap theo tháng + Album Yêu Thích ★ ngoại tuyến + Nhắc Giữ Chuỗi cục bộ (`Streak Guard`)**, **Studio Widget VIP & Slideshow 4 khung viền (Gold Glow / Neon Cyber / Polaroid)**, **Firebase Remote Config Explorer**, tra cứu `locket.cam`, chặn Google Play tự cập nhật đè bản vá (`Disable Play Store auto-updates`, opt-in) và xuất log lỗi.
- **Gold, Giao diện & Hiệu năng:** Mở khóa **Locket Gold**, viền/huy hiệu Gold, **Bảng màu Gold & Điểm nhấn 8 tông (`Custom Gold theme & accent color`, đổi màu Gold gốc khi vá & áp tức thì cho VIP Glow)**, **Studio Đổi Phông Chữ Toàn App (`Global custom app font` với 6 phông dựng sẵn + nạp file `.ttf`/`.otf` riêng qua SAF)**, **Kho 35 biểu tượng ứng dụng (`App Icon Studio`)** đổi tức thì chống reset, **chủ đề nền AMOLED đen tuyền (`#000000`) + 6 bảng màu tối**, **Monthly Rewind 24/7**, khóa **120Hz/90Hz**, FlashList 120Hz, **tăng tốc Lịch sử mượt như iOS** (kho lưu trữ 5.000 ảnh / 90 ngày, 24 luồng OkHttp, 768 MiB Glide disk cache, `<0.1ms` App Check), chọn tab khởi động mặc định, làm mờ nền kính và đổi tên app.
- **Camera Studio Pro, 3D LUT, GPU Video & Media:** **Bộ lọc màu điện ảnh 3D LUT (`.cube` trilinear + 4 LUT dựng sẵn Kodak 2383 / Fuji Eterna / Tokyo Neon / Pastel)**, **Thông số EXIF thật (`Build.MODEL`, tiêu cự, khẩu độ, ISO) & Chữ ký nhiếp ảnh góc trên-trái không đè caption**, **Kho Nháp Cục Bộ (`Local Drafts Vault`) chống mất ảnh khi hủy**, **Xưởng Vẽ Tay 8 màu, Cọ Làm Mờ Riêng Tư Mosaic & Đóng Chữ xuất thẳng `DCIM/Locket`**, **Chụp từ xa qua tai nghe Bluetooth & Lắc cổ tay thông minh**, **luôn hiện nút Zoom trên mọi thiết bị không có góc siêu rộng**, 15 bộ lọc màu GPU trực tiếp + **đồng bộ bộ lọc màu GPU (`uRgbMatrix`), dấu ngày phim Retro (`OverlayEffect`) & No-Crop lên Video Media3** (`TextureView`), **phơi sáng EV (`-2.0..+2.0`), vòng lấy nét vàng & bộ lọc riêng 2 ống kính**, **Pro-Mist, khung Leica / phim 35mm Kodak & Photobooth (`2×2 / 1×2 / 4-Strip / Polaroid Đôi` 1440px)**, khôi phục & **giả lập Thời tiết / Địa điểm (8 thành phố mẫu)**, ảnh 1440px+ 92%, `FHD_4_3`, tự lưu ảnh gửi & **bạn bè VIP (`DCIM/Locket/VIP`)**, đèn pin liên tục, đèn màn hình selfie, nút micro trực tiếp, bộ chú thích tiếng Việt và **tải hàng loạt khoảnh khắc**.
- **Bảo mật, Đăng nhập & Quyền riêng tư:** **Vượt lỗi Play Integrity khi tìm `@username`** (`locket.cam` + `fetchUserV2`), **giữ lại Locket đã bị xóa (`Keep deleted Lockets`)**, **luôn hiện đăng nhập bằng Email (`Always show email sign-in`)**, **tự động xóa sạch tọa độ GPS & EXIF nhạy cảm trước khi tải ảnh lên (`Privacy EXIF & GPS scrubber`)**, chống thu hồi tin nhắn (`Anti-unsend`), **khóa sinh trắc học / PIN cho App & Chat**, khiên ẩn thông báo & Đa nhiệm, tắt tiếng từng bạn bè cục bộ, xuất cuộc trò chuyện, chế độ ẩn danh (`Ghost Mode`), vượt reCAPTCHA, tự giả mạo chứng chỉ Firebase (`X-Android-Cert`), chặn quảng cáo và tắt telemetry.

### Zalo (89 bản vá)

Xem tài liệu nghiên cứu tại [`docs/zalo/`](docs/zalo/):
- **Quyền riêng tư & Chống thu hồi:** Giữ tin nhắn & ảnh đã thu hồi (nhãn đỏ `Đã thu hồi`), khóa cuộc trò chuyện chỉ đọc (`Read-only chats`), ẩn lượt xem Story (`1343`/`1356`), ẩn đang soạn tin, ẩn Đã xem (kèm nút đánh dấu đã đọc trong chat & trên thông báo), ẩn Đã nhận, xem trực tuyến ẩn danh, vượt bảo vệ chụp/quay màn hình, **Khiên tin nhắn (`Message Shield`)**, **Lịch sử thông báo cục bộ**, xác nhận trước khi gửi sticker, tắt DoH nội bộ và chặn telemetry/`AD_ID`.
- **Chặn quảng cáo & Giao diện:** Chặn toàn bộ quảng cáo (Nhật ký, Tin nhắn, Zalo Video, tài trợ, ngoại tuyến), ẩn zStyle/zBusiness, ẩn & tắt tiếng OA, ẩn Hộp Media/Kinh doanh, ẩn mục Video Nhật ký, ẩn gợi ý kết bạn & gợi ý sticker, tắt `@All`, lọc thông báo khuyến mãi, tùy biến thanh điều hướng, thanh điều hướng kính lỏng (`Liquid glass`), menu kính, viền sao chổi avatar 5 màu, chủ đề AMOLED đen tuyền, **tùy biến màu chữ khung chat & tỉ lệ cỡ chữ toàn app**, khôi phục nhạc trang cá nhân, mở khóa thẻ phân loại & biệt danh nhóm, đổi màu nhấn / biểu tượng / phông chữ / âm thanh.
- **Media, Sao lưu, Nhắn tin & Cuộc gọi:** Tải mọi media (tự chuyển JPEG XL → JPEG), gửi ảnh gốc, ép video gửi đi 1080p 8 Mbps 60 fps, **tin nhắn thoại chất lượng cao (HD Voice)**, giữ media hết hạn, **sao lưu Google Drive đầy đủ qua microG** (mở khóa sao lưu ảnh, gỡ giới hạn tuổi, tùy chỉnh chu kỳ 1h–24h), ghi âm/ghi hình cuộc gọi 1-1 & nhóm, định dạng văn bản `Aa`, mốc thời gian chính xác, giữ sáng màn hình khi chat, bong bóng chat (`Chat heads` đã sửa camera Mini Chat), **sao lưu cài đặt JSON an toàn**, kho tệp `ZVault`, nhân bản gói (`Zalo X0R`), sửa chữ ký `libnative_utils.so` và nhật ký lỗi kèm [`feedback-worker/`](feedback-worker/DEPLOY.md).

### Google Maps (64 bản vá)

Xem tài liệu kỹ thuật đầy đủ tại [`docs/maps/PATCH_CATALOG.md`](docs/maps/PATCH_CATALOG.md):
- **Trung tâm tùy chỉnh song ngữ (`Zaxor Maps`):** Truy cập ngay từ menu Tài khoản (`Customization`), tìm kiếm không dấu, **Master Pause**, sao lưu/khôi phục JSON theo allowlist (loại bỏ API key/proxy/email), đặt lại mặc định và chẩn đoán hook trực tiếp.
- **Giao diện, Quảng cáo & Quyền riêng tư:** Chủ đề AMOLED, Bản đồ sáng trên nền tối, mở khóa **120 Hz**, bo góc vuông, vùng bản đồ, giữ màn hình sáng, tắt rung, **HUD tốc độ & la bàn GPS nổi** (không cần quyền overlay), ẩn ghim quảng cáo & kết quả tài trợ, ẩn tóm tắt Gemini AI, chặn popup chụp màn hình, làm sạch link chia sẻ Maps, **mở trực tiếp link rút gọn `maps.app.goo.gl` qua HTTPS không cần Play Services**, **vượt màn hình thiết bị chưa chứng nhận Play Protect (`Device certification fix`)**, gỡ 11 quyền xâm phạm, chặn telemetry và HTTP Proxy chống rò rỉ.
- **Điều hướng, Giọng nói & An toàn giao thông:** Bộ định tuyến giọng nói (**ElevenLabs AI** → **System TTS** → **Gốc**), **khởi động sẵn & ưu tiên đọc tên đường TTS**, **chọn kênh âm thanh điều hướng (BYD stream 14 / Báo thức / Thông báo / Cuộc gọi / Gốc)**, nút zoom `+/−`, giữ đủ biểu tượng & xe 3D ở mọi phương tiện, bật/tắt PiP & Live Update Android 15/16, nâng cụm nút phải, chế độ tiết kiệm pin Pixel, hỗ trợ YouTube Music mod & mọi app nhạc Android Auto, chuông quá tốc độ, camera **OSM**, bẫy tốc độ **Blitzer.de**, **Flock ALPR** (+ tránh qua BRouter) và cảnh báo Waze/Flitsmeister.
- **Ngoại tuyến & Android Auto:** Lưu địa điểm & Lịch sử 100% cục bộ (nhập/xuất KML, Google Takeout `.zip`, GPX), tải bản đồ ngoại tuyến gỡ giới hạn kích thước, lối tắt Nhà & Cơ quan, **Android Auto gốc** cho mọi host cộng đồng, mở khóa mọi chế độ di chuyển + xe máy 2 bánh, kèm tùy chọn **microG-RE** (chống crash `ActivityResultRegistry`), **BYD EV** (pin/tầm chạy + cảm biến quán tính IMU dead-reckoning), **biểu tượng pin EV kèm phần trăm**, **Find Hub**, **Ditto 3D** và **Pokémon GO auto-catcher**.

### SoundCloud (40 bản vá)

Xem tài liệu kỹ thuật tại [`docs/soundcloud/`](docs/soundcloud/TEST_MATRIX.md):
- **Cài đặt & Phòng thu Âm thanh (`SoundCloud X0R`):** Menu song ngữ trong Cài đặt SoundCloud (`zaxor-soundcloud://settings`), **Software EQ 10 băng tần** (14 preset phòng thu), Preamp (`-18..+18 dB`), Bass Boost, Schroeder Reverb, chuẩn hóa âm lượng **ITU-R BS.1770 (`-14 LUFS`)**, **Bỏ qua khoảng lặng DSP (`Silence Skipper`)**, cân bằng trái/phải, Mono Downmix, Stereo Width và giới hạn âm lượng bảo vệ tai.
- **Phát nhạc, Luyện nghe & Android Auto:** Chỉnh tốc độ (`0.5x–2.0x`) + pitch-link, **Lặp đoạn A-B (`A-B Loop`)**, **Tự bỏ qua bài nghe thử 30 giây (`Auto-skip Previews`)**, **Lắc để chuyển bài / phát-tạm dừng (`Shake Controls`)**, chuyển bài mượt (`Crossfade 2s–8s`), **Hẹn giờ tắt nhạc vòng tròn (`Sleep Timer`)**, phát nhạc song song app khác (vẫn tự dừng khi có cuộc gọi), tự dừng khi rút tai nghe/Bluetooth, **Android Auto SDUI Home + hàng đợi Up Next**, quản lý bộ đệm ExoPlayer tối đa 20 GB, sửa thứ tự hàng đợi `Play next`, ẩn bình luận nổi, sửa ảnh bìa thông báo Android 13+ và chống ngắt dịch vụ nền Android 14–17.
- **Giao diện, Việt hóa & Hệ thống:** **Cờ phía client SoundCloud Go+**, **Ẩn thẻ quảng bá/tài trợ trên Feed**, **Gỡ hộp thoại đòi Google Play Services**, Việt hóa toàn diện + dịch nhãn SDUI trực tiếp, thanh điều hướng **Liquid Glass AGSL** (Android 13+), chủ đề **AMOLED** đen tuyền, **Material You**, đổi màu sóng nhạc theo mã hex, trình phát bìa vuông Whole Cover, tùy biến tab dưới, lọc Repost, giao diện mượt 120Hz, khôi phục Top Fans, widget tim đổi màu theo bìa nhạc, thống kê nghe nhạc 100% cục bộ, làm sạch link tracking, tối ưu pin, giữ sáng màn hình + lọc đêm, đổi tên app (`SoundCloud X0R`) và hạ `minSdkVersion`.

### Netflix (45 bản vá)

- **Cài đặt, Chống kiểm tra & Quyền riêng tư (`Netflix X0R`):** Nhúng banner song ngữ trực tiếp vào **Cài đặt ứng dụng** gốc + nút nổi `⚙ X0R` trên tab *Netflix của tôi* (kèm lối tắt & `zaxor-netflix://settings`), vượt bảo vệ chống chỉnh sửa (`libnfkill.so` non-root giữ Widevine L1), chặn ép cập nhật, **chặn Play Store tự cập nhật đè bản vá (`Disable Play Store auto-updates`, opt-in)**, chặn telemetry/analytics, **làm sạch liên kết chia sẻ xóa mã theo dõi (`trkid`/`shareUuid`/`unifiedEntityIdEncoded`/`/vn/`)**, **ẩn định danh thiết bị & mạng toàn diện (`ANDROID_ID`, xóa GAID, ẩn IP/gateway/SSID LAN, ẩn nhà mạng/SIM, ẩn VPN, giả lập Wi-Fi không giới hạn)**, tùy chọn gỡ `FLAG_SECURE` cho phép chụp ảnh màn hình giao diện và tùy chọn bỏ qua SSL pinning (giữ nguyên 3 chứng chỉ gốc `@raw/*`).
- **Chặn quảng cáo & Giao diện:** Bỏ qua quảng cáo video, ẩn quảng cáo khi tạm dừng (`Pause ads`), ẩn hàng Games, **ẩn từng nút thừa trên trình phát (`Moments`, `Cast`/`Altcast`, `Khóa`, `Báo lỗi`, `Tập tiếp`, `Key Plays`) không để lại khoảng trống**, **dọn sạch rác Trang chủ Compose Pinot (Billboard / Sắp ra mắt / Top 10 / Clips)**, **chặn popup quảng bá & nâng cấp gói (UMA)**, **tự động vào thẳng Profile (Auto-select profile)**, **Mở khóa toàn bộ ngôn ngữ danh mục (`Unlock catalog languages`) + lối tắt 1 chạm**, **tắt phản hồi rung toàn app (`Disable haptic feedback`)**, tùy biến/gỡ tab điều hướng dưới, chủ đề tối AMOLED, mở khóa **Danh mục thể loại ẩn (`Hidden categories`) & Surprise Me**, bật chia đôi màn hình đa cửa sổ và đổi tên app.
- **Trình phát nâng cao:** Tự động bỏ qua Intro & Recap **kèm tùy chọn tự bấm Tập tiếp ngay lập tức**, bỏ qua hộp thoại *"Bạn vẫn đang xem chứ?"*, tắt tự động phát, tắt giới hạn thời gian tạm dừng, giữ phát nền (`Background playback`), bật **Picture-in-Picture** mọi lúc, **khuếch đại âm lượng (`LoudnessEnhancer` +3 dB đến +15 dB chỉnh trực tiếp)**, **mặc định phóng to toàn màn hình (`Default fill-screen video zoom`)**, **gỡ giới hạn băng thông mạng di động 4G/5G (`BwCap`)**, **tự chọn ngôn ngữ Âm thanh & Phụ đề mặc định (`Default audio & subtitle language`)**, **mở rộng thanh tốc độ phát tới `3.0x` chuẩn bước `0.25x` & nhớ tốc độ xuyên suốt**, **tùy biến giao diện phụ đề trực tiếp trong app**, ẩn cảnh báo độ tuổi, chống thu nhỏ danh đề cuối phim (`Post-Play`), giữ độ sáng màn hình, tôn trọng khóa xoay màn hình, tùy chỉnh bước tua đúp (`Double-tap seek`), tùy chỉnh tốc độ nhấn giữ (`Hold-to-speedup`), **vuốt dọc chỉnh Độ sáng / Âm lượng (kiểu MX Player)**, **ép mở Codec AV1 / HDR10 / Dolby Vision / AV1 HDR10+ kèm tùy chọn Ép SDR tắt HDR**, **tối ưu tải phim Offline & âm thanh đa kênh** và giữ sáng màn hình kèm hẹn giờ tắt.

### Messenger (51 bản vá)

Xem hướng dẫn 100% Tiếng Việt tại [`docs/messenger/HUONG_DAN_VI.md`](docs/messenger/HUONG_DAN_VI.md) và báo cáo kỹ thuật / kiểm thử máy thật (Android 15 + Non-Root Android 12) tại [`docs/messenger/PATCH_CATALOG.md`](docs/messenger/PATCH_CATALOG.md):
- **Trung tâm điều khiển 100% Tiếng Việt / English (`Messenger X0R`) & Coexistence:** Nhúng trực tiếp trong Cài đặt Messenger + nút nổi `X0R` + lối tắt màn hình chính bản địa hóa + deep link `zaxor-messenger://settings` (vượt hoàn toàn cơ chế chuyển hướng splash khi khởi động lạnh của `M4aAppComponentFactory`), tùy chọn đặt sẵn giao diện **Tiếng Việt** ngay khi vá (`Default settings language`), bộ nhớ đệm cài đặt lock-free **0% CPU spin**, **Tạm dừng toàn bộ bản vá**, **CrashGuard Safe Mode**, sao lưu/khôi phục JSON theo allowlist, **cài song song cùng Facebook/Instagram** và khôi phục tin cậy bản ký lại (FBNS / Threads / Instagram).
- **Quicksnap & Ảnh/Video xem 1 lần (`View Once`) — 3 bản vá mới + nâng cấp Chụp màn hình:** **Xem lại không giới hạn & chống báo đã xem** trên cả Quicksnap (`MsgrQuicksnapConsumptionRepositoryImpl` + `FBQuicksnapMarkSeenMutation`) lẫn View Once (thường + GraphQL `UpdateEphemeralMediaStateMutation`/`ExecuteEphemeralMediaAction` + E2EE MSYS `SdkViewOnceActionSendBinder` & `MailboxFeature`), **nút 💾 Lưu nổi + Tự động lưu theo trang vuốt** và mở khóa nút Lưu gốc E2EE qua `MediaStore` non-root (JPEG/PNG/WebP/MP4), **nút ✓ Chọn tất cả / Bỏ chọn (1 chạm, tự nạp nhiều trang)** trong màn hình chọn bạn bè & danh sách Quicksnap, cùng gỡ chặn chụp màn hình Quicksnap & View Once an toàn nhánh nhảy.
- **Quyền riêng tư & Tàng hình (10 bản vá):** Ẩn đã xem (cả chat thường lẫn E2EE MSYS), **ẩn đã nhận `/t_dr_batch` an toàn sau `monitor-exit`**, ẩn đang gõ (thường + E2EE), **ẩn trạng thái trực tuyến 4 kênh nhưng vẫn thấy chấm xanh người khác**, xem Story ẩn danh, **xem lại Quicksnap & View Once**, chống thu hồi tin nhắn + **Nhật ký tin nhắn cục bộ (gồm cả chat tắt thông báo)**, cho phép chụp/quay màn hình Android 14/15 kèm khiên chống xung đột tự động với **Khóa riêng tư**.
- **Chặn Quảng cáo, Meta AI & Dọn dẹp (16 bản vá):** Lọc quảng cáo hộp thư `589+` (`AdContextData`), gỡ toàn diện Meta AI (tự tách tiền tố MobileConfig + chặn `MobileConfigUnsafeContext.(J)Z` + FAB/tab AI & MUSE/toolbar/menu), ẩn tóm tắt tin chưa đọc AI, ẩn sticker AI, ẩn QuickPromotion / banner doanh nghiệp / mẹo Ghi chú, ẩn Stories/Subtabs/PYMK/nút Facebook/tab Danh bạ/tab Thông báo/Khoảnh khắc & Reels/nhãn dán Avatar/nút thừa menu chat.
- **Media, Trò chuyện, Giao diện & Chống theo dõi (22 bản vá):** Gửi ảnh gốc tới 20 MB, video passthrough tới 25 MB, **lưu Quicksnap & View Once**, **chọn tất cả người nhận Quicksnap**, **tự chuyển âm thanh xHE-AAC → AAC-LC sửa video không gửi được**, sửa video trong bong bóng chat (`TextureView`), sửa lỗi nút chọn Google Photos (`SecureContextHelper IntentScope`) + đổi gói Photos, mở link trình duyệt ngoài, chặn vuốt bật tin tự hủy, viết Ghi chú 60–500 ký tự, giữ Story khi hết giờ, **phát âm báo tin nhắn trong khung chat đang mở**, chủ đề **AMOLED đen tuyền 0% CPU spin**, **thanh tab kính mờ nổi**, mở khóa Bong bóng chat + chia đôi màn hình, giữ sáng màn hình, đổi tên app, chống Play Store tự ghi đè và chặn toàn diện Analytics2/XAnalytics/Ad Dwell/MQTT telemetry/PhoneID sync.

### Tự biên dịch từ mã nguồn

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test :extensions:maps:test :extensions:soundcloud:test :extensions:netflix:test :extensions:messenger:test
```

Tệp gói `.mpp` được xuất tại `patches/build/libs/patches-*.mpp`.

### Giấy phép & Ghi nhận

Dự án được phát hành theo giấy phép [GNU General Public License v3.0](LICENSE). Xem tệp [NOTICE](NOTICE) để biết chi tiết điều khoản 7c của Morphe và ghi nhận các dự án nguồn mở đóng góp.

---

<a id="en"></a>

## English

**KazeXor Patches** is an open-source, 100% non-root multi-app Android patch suite compatible with **Morphe**, covering **6 apps**: **Locket Widget**, **Zalo**, **Google Maps**, **SoundCloud**, **Netflix**, and **Messenger**. Every app ships with an integrated bilingual (**Vietnamese / English**) in-app settings hub featuring live toggles, diacritic-insensitive search, global **Master Pause**, and portable JSON backup/restore.

### Installation (Morphe Manager)

Click **Add to Morphe** at the top of this page, or add the repository manually in **Morphe Manager → Sources → `+`**:

```text
https://github.com/K4Z3X0R/kazexor-patches
```

| App | In-App Brand | Package | Recommended Version | Bundle Format |
| :--- | :--- | :--- | :--- | :--- |
| **Locket Widget** | `Locket X0R` | `com.locket.Locket` | `1.247.3` (`636`), `1.247.1` | Universal `.apkm` |
| **Zalo** | `Zalo X0R` | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Google Maps** | `Zaxor Maps` | `com.google.android.apps.maps` | `26.47.00.1022347503` (`1068892333`) | `arm64-v8a` split `.xapk` / `.apkm` |
| **SoundCloud** | `SoundCloud X0R` | `com.soundcloud.android` | `2026.12.03-release`, `2026.11.20`, `2026.11.02` | Universal `.apkm` |
| **Netflix** | `Netflix X0R` | `com.netflix.mediaclient` | `9.95.0` (`74918`), `9.94.0`, `9.93.0`, `9.92.0` | Universal `.apkm` |
| **Messenger** | `Messenger X0R` | `com.facebook.orca` | `589.0.0.118.98` (`347826165`), `588.1.0.66.98` | `arm64-v8a` `.apk` (`nodpi`) |

### Locket Widget (103 Patches)

See [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md) for full engineering details:
- **Settings, Analytics & Widgets (`Locket X0R`):** Bilingual bottom-sheet settings hub, JSON backup/restore, live **Cache Manager**, offline **Locket Wrapped Analytics** (Top 10 Friends leaderboard, streak, peak hour & `1080×1080` share card export), **Memories Heatmap Calendar + Offline Favorites ★ Album + Local Streak Guard Reminder**, **VIP-Only Home Widget Slideshow & Custom Frames (Gold Glow / Neon Cyber / Polaroid)**, **Firebase Remote Config Explorer**, `locket.cam` lookup, opt-in **Disable Play Store auto-updates** (manifest `Int.MAX_VALUE` with in-app `PackageInfo` spoofing), and diagnostic logs.
- **Gold, Typography, Themes & Performance:** Unlock **Locket Gold**, Gold ring/badge, **Custom Gold Theme & 8-Color Accent Studio** (patch-time Gold palette + live VIP Glow tinting), **Global Custom App Font Studio** (6 curated styles + Android 15-safe SAF `.ttf`/`.otf` font file import), **35-Icon App Icon Studio** (live launcher switcher with anti-reset lock), **AMOLED pitch-black (`#000000`) & 6 dark backdrop palettes**, **Monthly Rewind 24/7**, **120Hz/90Hz refresh lock**, 120Hz FlashList, **iOS-smooth History & archive boost** (5,000-photo 90-day archive, 24× OkHttp parallel downloads, 768 MiB Glide disk cache, `<0.1ms` App Check fast-fail), selectable start tab, frosted blur, and custom app name.
- **Camera Studio Pro, 3D LUT, GPU Video & Media:** **3D LUT (`.cube`) Cinema Color Grading Studio** (trilinear interpolation + 4 built-in film LUTs + custom `.cube` import), **Real EXIF Camera Metadata & Caption-Safe Corner Signatures**, **Private Local Drafts Vault**, **Interactive Touch Doodle, Privacy Mosaic Blur & Stamp Photo Editor (`DCIM/Locket` export)**, **Bluetooth Headset Remote Shutter & Foreground Wrist-Shake Gestures**, **Always Show Camera Zoom Button** (devices without ultra-wide lenses), 15 live GPU camera filters + **Media3 GPU video color grading (`uRgbMatrix`), Retro Date Stamp (`OverlayEffect`) & No-Crop video fit** (`TextureView`), **hardware EV (`-2.0..+2.0`), golden Tap-to-Focus reticle & Dual-Lens filter presets**, **Black Pro-Mist, Leica / 35mm Kodak frames & Photobooth Collage Studio (`1440px`)**, restored live & **custom Weather / Location spoofer**, 1440px+ 92% photos, `FHD_4_3` fast capture, auto-save sent & **VIP moments (`DCIM/Locket/VIP`)**, always-on torch, selfie screen flash, live mic toggle, Vietnamese captions, and **bulk save moments**.
- **Privacy, Auth & Security:** **Bypass Play Integrity for `@username` search** (`locket.cam` + `fetchUserV2`), **Keep Deleted Lockets (Anti-Delete Moments)**, **Always Show Email Sign-In**, **Lossless Privacy EXIF & GPS Scrubber on JPEG uploads**, persistent **Anti-unsend**, **biometric/PIN App & Chat lock**, notification & recents privacy shields, per-friend feed & notification mute, full chat exporter, Ghost Mode, reCAPTCHA bypass, Firebase `X-Android-Cert` spoofing, ad removal, and telemetry disabling.

### Zalo (89 Patches)

See [`docs/zalo/`](docs/zalo/) for full research and test matrices:
- **Privacy & Anti-Recall:** Keep recalled messages & photos (`Đã thu hồi` / `Recalled`), Read-only chats, hide Story views (`1343`/`1356`), hide typing, hide read & delivery receipts (with in-chat and notification mark-as-read actions), private online status, conversation protection bypass, **Message Shield**, **local Notification History**, confirm before sticker send, disable built-in DoH, and full telemetry/`AD_ID` removal.
- **Ad-Free & Customization:** Remove Feed, Messages, Zalo Video, sponsored, and offline ads; hide zStyle/zBusiness, OA accounts, Media/Business boxes, Feed Video section, friend & sticker suggestions; mute `@All`; filter promo notifications; customize navigation tabs, Liquid glass nav bar & menus, 5-color animated avatar comet border, true-black AMOLED theme, **custom chat text colors & app font scale**, profile music restore, unlock chat labels & group nicknames, custom accent, icon, font, and sounds.
- **Media, Backup, Messaging & Calls:** Download all media (with JPEG XL → JPEG conversion), send original-quality photos, 1080p 8 Mbps 60 fps outgoing video, **HD voice messages**, keep expired media, **complete Google Drive backup via microG** (photo backup unlock, no age limit, 1h–24h interval), 1-1 & group audio/video call recording, `Aa` rich text formatting, exact timestamps, keep screen awake in chat, Chat heads (with Mini Chat camera fix), hardened **JSON Settings Backup**, `ZVault`, clone package (`Zalo X0R`), `libnative_utils.so` fix, and Bug log ([`feedback-worker/`](feedback-worker/DEPLOY.md)).

### Google Maps (64 Patches)

See [`docs/maps/PATCH_CATALOG.md`](docs/maps/PATCH_CATALOG.md):
- **Bilingual Customization Hub (`Zaxor Maps`):** Accessible from the Account sheet, with allowlisted JSON backup/restore (excludes API keys, proxy credentials, and emails), safe reset, and live hook diagnostics.
- **UI, Ad-Free & Privacy:** AMOLED Black theme, Light map on dark UI, **120 Hz** unlock, Rectangle shapes, map region override, keep screen awake, disable haptics, draggable **Live GPS Speed & Compass HUD** (zero overlay permissions), block promoted pins & sponsored search results, hide Gemini AI summaries, suppress screenshot share popup, clean shared links, **direct HTTPS `maps.app.goo.gl` short-link expansion without Play Services**, **Play Protect uncertified-device lockout fix**, remove 11 invasive permissions, block telemetry, and fail-closed HTTP Proxy.
- **Navigation, Voice & Safety:** Conflict-free **VoiceSynthesisRouter** (**ElevenLabs AI** → **System TTS** → **Stock**), **TTS startup warmup & synthesized street-name preference**, **selectable navigation audio channel (BYD stream 14 / Alarm / Notification / Voice Call / Stock)**, zoom buttons, keep all map icons & 3D navatar across all modes, PiP & Android 15/16 Live Update toggles, elevated nav buttons, Pixel Power Saving mode, modded YouTube Music & Android Auto media support, speeding chime, **OSM** cameras, **Blitzer.de** mobile traps, **Flock ALPR** (+ BRouter avoidance), and Waze/Flitsmeister alert feeds.
- **Offline & Android Auto:** 100% on-device Offline Saved Places & Timeline (KML, Google Takeout `.zip`, GPX), unlimited resizable Offline Maps, Home & Work chips, **Native Android Auto** projection for Google AA & community hosts, unrestricted travel modes + two-wheeler default, plus opt-in **microG-RE** (with `ActivityResultRegistry` crash guard), **BYD EV** (battery/range card + dead-reckoning IMU sensors), **EV arrival battery pill**, **Find Hub**, **Ditto 3D**, and **Pokémon GO auto-catcher**.

### SoundCloud (40 Patches)

See [`docs/soundcloud/TEST_MATRIX.md`](docs/soundcloud/TEST_MATRIX.md):
- **Settings & Audio Studio (`SoundCloud X0R`):** Bilingual Compose Settings row (`zaxor-soundcloud://settings`), **10-band Software Biquad EQ** (14 studio presets), Preamp (`-18..+18 dB`), Bass Boost, Schroeder Reverb, **ITU-R BS.1770 Loudness Normalizer (`-14 LUFS`)**, **DSP Silence Skipper**, Stereo Balance, Mono Downmix, Stereo Width, and Safe Volume Ceiling.
- **Playback, Practice & Android Auto:** Speed (`0.5x–2.0x`) + pitch-link, **A-B Loop**, **Auto-skip 30s Go+ Previews**, **Shake Controls** (next / play-pause), smooth cubic crossfade (`2s–8s`), circular **Sleep Timer** dial, play along with other apps (still pauses for calls), auto-pause on headset disconnect, **Android Auto SDUI Home + Up Next queue**, ExoPlayer stream cache manager (up to 20 GB), FIFO `Play next` queue ordering, hide floating comments, Android 13+ notification artwork fix, and Android 14–17 foreground service guard.
- **Localization, Themes & System:** **SoundCloud Go+ client-side flags**, **Hide Feed Promoted/Sponsored cards**, **Remove Google Play Services dialog**, full Vietnamese localization + live SDUI translation, opt-in AGSL **Liquid Glass** tab bar & mini-player (Android 13+), **AMOLED** dark theme, **Material You**, custom hex waveform color, Whole Cover player, customizable bottom tabs, Feed repost filter, 120Hz Smooth UI, Top Fans restore, dynamic cover-tinted widget heart, private local listening stats, URL tracking cleaner, battery optimization, night dimmer, custom app name (`SoundCloud X0R`), and lower `minSdkVersion`.

### Netflix (45 Patches)

- **Settings, Integrity & Privacy (`Netflix X0R`):** Native bilingual entry banner embedded directly inside Netflix's **App Settings** screen + floating `⚙ X0R` quick pill on *My Netflix* (plus launcher shortcuts & `zaxor-netflix://settings`), native tamper protection bypass (`libnfkill.so`, Widevine L1 preserved), bypass forced updates, opt-in **Disable Play Store auto-updates** (manifest `versionCode` bump), block telemetry & analytics, **sanitize sharing links** (strip `trkid`/`shareUuid`/`unifiedEntityIdEncoded`/`vlang` & optional locale prefix), **comprehensive device & network privacy** (`ANDROID_ID`, zero GAID, blank LAN IP/gateway/SSID, hide carrier/SIM metadata, hide VPN, report unmetered Wi-Fi), opt-in UI screenshot support (strip `FLAG_SECURE`), and opt-in SSL pinning bypass (preserving Netflix's bundled `@raw/*` root CAs).
- **Ad-Free & Interface:** Skip video ads, hide pause ads, hide Games rows, **hide player overlay buttons (`Moments`, `Cast`/`Altcast`, `Lock`, `Report a Problem`, `Next Episode`, `Key Plays`) with zero empty gaps**, **declutter Compose Pinot Home feed rows (Billboard / Coming Soon / Top 10 / Clips)**, **block UMA promo & upsell popups**, **auto-select saved profile on startup**, **Unlock catalog languages & 1-tap Profile Languages shortcut**, **disable haptic feedback (View/Compose/Vibrator)**, remove/customize bottom nav tabs, AMOLED dark theme, unlock **Hidden categories & Surprise Me**, split-screen multi-window support, and custom app name.
- **Enhanced Playback:** Auto-skip intros & recaps **plus optional immediate Next Episode**, skip *"Are you still watching?"*, disable autoplay, disable pause timeout, **background playback**, **Picture-in-Picture** always on, **audio volume boost (`LoudnessEnhancer` +3 dB to +15 dB live-adjustable)**, **default fill-screen crop-to-fill video zoom**, **remove cellular bitrate cap (`BwCap` 600 kbps & auto-throttle)**, **default preferred audio & subtitle language**, keep screen brightness, respect rotation lock, custom double-tap seek step, custom hold-to-speedup rate, **expanded 3.0x playback speed slider with clean 0.25x steps & persistent speed across episodes**, **in-app custom subtitle styling (color, 75%–175% size, background, drop shadow)**, **hide content advisory & rating badge**, **disable Post-Play credit shrink**, **MX-Player-style vertical brightness & volume swipe gestures**, **unlock AV1 / HDR10 / Dolby Vision / AV1 HDR10+ with opt-in Force SDR (disable HDR)**, **multi-channel offline surround & download tweaks**, and keep screen awake with Sleep Timer.

### Messenger (51 Patches)

See [`docs/messenger/PATCH_CATALOG.md`](docs/messenger/PATCH_CATALOG.md), [`docs/messenger/HUONG_DAN_VI.md`](docs/messenger/HUONG_DAN_VI.md) (100% Vietnamese guide), and [`docs/messenger/TEST_RESULTS.md`](docs/messenger/TEST_RESULTS.md) for verified Android 15 & genuine non-root Android 12 test evidence:
- **100% Vietnamese / English Control Hub (`Messenger X0R`) & Coexistence:** Embedded Messenger Settings banner, compact `X0R` quick pill, localized dynamic launcher shortcut, cold/warm `zaxor-messenger://settings` deep link (with `M4aAppComponentFactory` cold-start splash bypass), patch-time `Default settings language` option (`Auto` / `Tiếng Việt` / `English`), lock-free settings cache (**zero CPU spin**), **Master Pause**, **CrashGuard Safe Mode**, allowlisted JSON v1 backup/restore, **side-by-side install alongside Facebook/Instagram**, and re-signed trust recovery (FBNS & Threads/Instagram hand-offs).
- **Quicksnap & View Once Suite (3 New Patches + Upgraded Screenshot Freedom):** **Unlimited replay & anti-seen** across Quicksnap (`MsgrQuicksnapConsumptionRepositoryImpl` + `FBQuicksnapMarkSeenMutation`) and View Once (Classic + GraphQL `UpdateEphemeralMediaStateMutation`/`ExecuteEphemeralMediaAction` + E2EE MSYS `SdkViewOnceActionSendBinder` & `MailboxFeature`), **draggable 💾 Save pill + swipe-aware Auto-Save** & E2EE native Save unlock via 100% non-root `MediaStore` (JPEG/PNG/WebP/MP4), **1-tap ✓ Select All / Clear All with multi-page auto-pagination** in Quicksnap audience pickers & list editors, plus branch-safe `FLAG_SECURE` bypass on Quicksnap & E2EE View Once.
- **Privacy & Ghost Mode (10 Patches):** Hide read receipts (standard + E2EE MSYS), **monitor-safe hide delivery receipts (`/t_dr_batch`)**, hide typing indicator (standard + E2EE), **4-channel Appear Offline while keeping others' active dots**, anonymous story viewing, **keep & replay Quicksnap & View Once**, keep unsent messages + **local Message Log (including muted chats)**, allow screenshots & screen recording (Android 14/15 + Quicksnap/View Once) with automatic mutual-exclusion conflict guard against **Secure chat (`FLAG_SECURE`)**.
- **Ads, Meta AI & Declutter (16 Patches):** `589+` inbox ad filtering (`AdContextData`), comprehensive Meta AI removal (dynamic MobileConfig prefix + `MobileConfigUnsafeContext.(J)Z` override + FAB/AI & MUSE tabs/toolbar/menu), hide AI unread summaries & AI stickers, block QuickPromotions/business ad banners/growth prompts, and modular decluttering of Stories tray, inbox subtabs, PYMK, Facebook buttons, People tab, Notifications tab, Moments/Reels badge, avatar stickers, and chat menu clutter.
- **Media, Conversations, Appearance & Tracking (22 Patches):** Original photo quality (20 MB), video passthrough (25 MB), **save Quicksnap & View Once media**, **Quicksnap Select All recipients**, **xHE-AAC → AAC-LC audio transcoding fix**, chat-head `TextureView` video fix, `SecureContextHelper IntentScope` external Photos picker fix & custom package redirect, external link routing, disable disappearing-messages swipe-up, longer Notes (60–500 chars), hold stories at end, **play sound in open chat**, **zero-CPU-spin AMOLED dark theme**, **Liquid Glass** translucent floating tab bar, Chat Heads + split-screen unlock, keep screen awake, custom app name, version code spoofing, and Analytics2/XAnalytics/Ad Dwell/MQTT telemetry/PhoneID sync blockers.

### Building Locally

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test :extensions:maps:test :extensions:soundcloud:test :extensions:netflix:test :extensions:messenger:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

### License & Attributions

Licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for Morphe section 7c compliance and full third-party attributions.
