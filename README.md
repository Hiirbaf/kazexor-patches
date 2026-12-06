# KazeXor Patches

[Tiếng Việt](#vi) · [English](#en) · [Danh sách bản vá (`PATCHES.md`)](PATCHES.md) · [Releases](https://github.com/k4z3x0r/kazexor-patches/releases)

Bộ bản vá mã nguồn mở đa ứng dụng (100% Non-Root) dành cho Android, tương thích với **Morphe** — hiện hỗ trợ **6 ứng dụng** gồm **Locket Widget**, **Zalo**, **Google Maps**, **ChatGPT**, **SoundCloud** và **Netflix**, tất cả đều tích hợp menu cài đặt song ngữ trực tiếp trong ứng dụng.

<a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

<!-- PATCHES_START -->
> **[v1.11.1](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.11.1)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**298 patches** across **5 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.google.android.apps.maps" width="24" height="24" align="absmiddle" alt=""> [**Google Maps**](PATCHES.md#google-maps-comgoogleandroidappsmaps) | 64 | `26.47.00.1022347503` | [`com.google.android.apps.maps`](https://play.google.com/store/apps/details?id=com.google.android.apps.maps) |
| 2 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 88 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 3 | <img src="https://publicmetadata.co.uk/com.netflix.mediaclient" width="24" height="24" align="absmiddle" alt=""> [**Netflix**](PATCHES.md#netflix-comnetflixmediaclient) | 31 | `9.95.0 build 3 74918`, `9.94.0 build 2 74816`, `9.93.0 build 8 74808`, `9.92.0 build 9 74772` | [`com.netflix.mediaclient`](https://play.google.com/store/apps/details?id=com.netflix.mediaclient) |
| 4 | <img src="https://publicmetadata.co.uk/com.soundcloud.android" width="24" height="24" align="absmiddle" alt=""> [**SoundCloud**](PATCHES.md#soundcloud-comsoundcloudandroid) | 33 | `2026.12.03-release`, `2026.11.20-release`, `2026.11.02-release` | [`com.soundcloud.android`](https://play.google.com/store/apps/details?id=com.soundcloud.android) |
| 5 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 82 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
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
| **ChatGPT** | `ChatGPT X0R` | `com.openai.chatgpt` | `1.2026.335`, `1.2026.328` | Universal `.apkm` |
| **SoundCloud** | `SoundCloud X0R` | `com.soundcloud.android` | `2026.12.03-release`, `2026.11.20`, `2026.11.02` | Universal `.apkm` |
| **Netflix** | `Netflix X0R` | `com.netflix.mediaclient` | `9.95.0` (`74918`), `9.94.0`, `9.93.0`, `9.92.0` | Universal `.apkm` |

### Locket Widget (88 bản vá)

Xem báo cáo kỹ thuật tại [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md):
- **Cài đặt, Sao lưu & Chẩn đoán (`Locket X0R`):** Bottom sheet phong cách Locket song ngữ tức thì, tìm kiếm không dấu, **Master Pause**, sao lưu/khôi phục JSON, trình dọn bộ nhớ đệm (`Cache Manager`), **Locket Wrapped & Thống kê ngoại tuyến** (Top 10 bạn thân, chuỗi ngày, khung giờ đỉnh & xuất thẻ `1080×1080`), **Firebase Remote Config Explorer**, tra cứu `locket.cam` và xuất log lỗi.
- **Gold, Giao diện & Hiệu năng:** Mở khóa **Locket Gold**, viền/huy hiệu Gold, **Kho 35 biểu tượng ứng dụng (`App Icon Studio`)** đổi tức thì chống reset, **chủ đề nền AMOLED đen tuyền (`#000000`) + 6 bảng màu tối**, **Monthly Rewind 24/7**, khóa **120Hz/90Hz**, FlashList 120Hz, **tăng tốc Lịch sử mượt như iOS** (kho lưu trữ 5.000 ảnh / 90 ngày, 24 luồng OkHttp, 768 MiB Glide disk cache, ngắt nhanh `<0.1ms` App Check tránh khựng 600–900ms), chọn tab khởi động mặc định, làm mờ nền kính và đổi tên app.
- **Camera Studio Pro, GPU Video & Media:** 15 bộ lọc màu GPU trực tiếp trên khung ngắm & ảnh chụp + **đồng bộ bộ lọc màu GPU (`uRgbMatrix`), dấu ngày phim Retro (`OverlayEffect`) & No-Crop lên Video Media3** (kèm trình phát `TextureView` mượt góc bo tròn), **phơi sáng cảm biến EV (`-2.0..+2.0`), vòng lấy nét vàng & bộ lọc riêng cho camera trước/sau**, **quầng Pro-Mist 1/8–1/2, khung Leica chấm đỏ / phim 35mm Kodak & Studio Ghép Ảnh Photobooth (`2×2 / 1×2 / 4-Strip / Polaroid Đôi` 1440px)**, khôi phục & **giả lập nhãn Thời tiết / Địa điểm tùy chỉnh (8 thành phố mẫu)**, ảnh 1440px+ 92%, giới hạn `FHD_4_3` chụp nhanh, tự lưu ảnh đã gửi, **tự động lưu khoảnh khắc từ bạn bè VIP (`DCIM/Locket/VIP`)**, đèn pin liên tục, đèn màn hình selfie, nút micro trực tiếp, bộ chú thích tiếng Việt + tự tạo chú thích riêng và **tải hàng loạt khoảnh khắc**.
- **Bảo mật & Quyền riêng tư:** Chống thu hồi tin nhắn (`Anti-unsend`), **khóa sinh trắc học / PIN cho App & Chat**, khiên ẩn nội dung thông báo đẩy, ẩn màn hình trong Đa nhiệm, tắt tiếng từng bạn bè cục bộ, xuất toàn bộ cuộc trò chuyện, chế độ ẩn danh (`Ghost Mode`), vượt reCAPTCHA, tự giả mạo chứng chỉ Firebase (`X-Android-Cert`), chặn quảng cáo và tắt telemetry.

### Zalo (65 bản vá)

Xem tài liệu nghiên cứu tại [`docs/zalo/`](docs/zalo/):
- **Quyền riêng tư & Chống thu hồi:** Giữ tin nhắn & ảnh đã thu hồi (nhãn đỏ `Đã thu hồi`), khóa cuộc trò chuyện chỉ đọc (`Read-only chats`), ẩn lượt xem Story (`1343`/`1356`), ẩn đang soạn tin, ẩn Đã xem (kèm nút đánh dấu đã đọc trong chat & trên thông báo), ẩn Đã nhận, xem trực tuyến ẩn danh, vượt bảo vệ chụp/quay màn hình, **Khiên tin nhắn (`Message Shield`)**, **Lịch sử thông báo cục bộ**, xác nhận trước khi gửi sticker và chặn telemetry/`AD_ID`.
- **Chặn quảng cáo & Giao diện:** Chặn toàn bộ quảng cáo (Nhật ký, Tin nhắn, Zalo Video, tài trợ, ngoại tuyến), ẩn zStyle/zBusiness, ẩn & tắt tiếng OA, ẩn Hộp Media/Kinh doanh, ẩn mục Video Nhật ký, ẩn gợi ý kết bạn & gợi ý sticker, tắt `@All`, lọc thông báo khuyến mãi, tùy biến thanh điều hướng, thanh điều hướng kính lỏng (`Liquid glass`), menu kính, viền sao chổi avatar 5 màu, chủ đề AMOLED đen tuyền, đổi màu nhấn / biểu tượng / phông chữ / âm thanh.
- **Media, Sao lưu, Nhắn tin & Cuộc gọi:** Tải mọi media (tự chuyển JPEG XL → JPEG), gửi ảnh gốc, ép video gửi đi 1080p 8 Mbps 60 fps, giữ media hết hạn, **sao lưu Google Drive đầy đủ qua microG** (mở khóa sao lưu ảnh, gỡ giới hạn tuổi, tùy chỉnh chu kỳ 1h–24h), ghi âm/ghi hình cuộc gọi 1-1 & nhóm, định dạng văn bản `Aa`, mốc thời gian chính xác, giữ sáng màn hình khi chat, bong bóng chat (`Chat heads` đã sửa camera Mini Chat), **sao lưu cài đặt JSON an toàn**, kho tệp `ZVault`, nhân bản gói (`Zalo X0R`), sửa chữ ký `libnative_utils.so` và nhật ký lỗi kèm [`feedback-worker/`](feedback-worker/DEPLOY.md).

### Google Maps (64 bản vá)

Xem tài liệu kỹ thuật đầy đủ tại [`docs/maps/PATCH_CATALOG.md`](docs/maps/PATCH_CATALOG.md):
- **Trung tâm tùy chỉnh song ngữ (`Zaxor Maps`):** Truy cập ngay từ menu Tài khoản (`Customization`), tìm kiếm không dấu, **Master Pause**, sao lưu/khôi phục JSON theo allowlist (loại bỏ API key/proxy/email), đặt lại mặc định và chẩn đoán hook trực tiếp.
- **Giao diện, Quảng cáo & Quyền riêng tư:** Chủ đề AMOLED, Bản đồ sáng trên nền tối, mở khóa **120 Hz**, bo góc vuông, vùng bản đồ, giữ màn hình sáng, tắt rung, **HUD tốc độ & la bàn GPS nổi** (không cần quyền overlay), ẩn ghim quảng cáo & kết quả tài trợ, ẩn tóm tắt Gemini AI, chặn popup chụp màn hình, làm sạch link chia sẻ Maps, **mở trực tiếp link rút gọn `maps.app.goo.gl` qua HTTPS không cần Play Services**, **vượt màn hình thiết bị chưa chứng nhận Play Protect (`Device certification fix`)**, gỡ 11 quyền xâm phạm, chặn telemetry và HTTP Proxy chống rò rỉ.
- **Điều hướng, Giọng nói & An toàn giao thông:** Bộ định tuyến giọng nói (**ElevenLabs AI** → **System TTS** → **Gốc**), **khởi động sẵn & ưu tiên đọc tên đường TTS**, **chọn kênh âm thanh điều hướng (BYD stream 14 / Báo thức / Thông báo / Cuộc gọi / Gốc)**, nút zoom `+/−`, giữ đủ biểu tượng & xe 3D ở mọi phương tiện, bật/tắt PiP & Live Update Android 15/16, nâng cụm nút phải, chế độ tiết kiệm pin Pixel, hỗ trợ YouTube Music mod & mọi app nhạc Android Auto, chuông quá tốc độ, camera **OSM**, bẫy tốc độ **Blitzer.de**, **Flock ALPR** (+ tránh qua BRouter) và cảnh báo Waze/Flitsmeister.
- **Ngoại tuyến & Android Auto:** Lưu địa điểm & Lịch sử 100% cục bộ (nhập/xuất KML, Google Takeout `.zip`, GPX), tải bản đồ ngoại tuyến gỡ giới hạn kích thước, lối tắt Nhà & Cơ quan, **Android Auto gốc** cho mọi host cộng đồng, mở khóa mọi chế độ di chuyển + xe máy 2 bánh, kèm tùy chọn **microG-RE** (chống crash `ActivityResultRegistry`), **BYD EV** (pin/tầm chạy + cảm biến quán tính IMU dead-reckoning), **biểu tượng pin EV kèm phần trăm**, **Find Hub**, **Ditto 3D** và **Pokémon GO auto-catcher**.

### ChatGPT (40 bản vá)

Xem tài liệu kỹ thuật tại [`docs/chatgpt/PATCH_CATALOG.md`](docs/chatgpt/PATCH_CATALOG.md):
- **Cài đặt & Năng suất (`ChatGPT X0R`):** Nhúng ngay trong Cài đặt ChatGPT + lối tắt `zaxor-chatgpt://settings`, xuất cuộc trò chuyện 4 định dạng (`.md`, `.html`, `.json`, `.txt`), sao lưu hàng loạt, tìm kiếm SQLite cục bộ, trích xuất khối mã nguồn, thống kê chat ngoại tuyến, thư viện Prompt Việt/Anh, sao chép văn bản thuần, lọc tracking URL (`utm_source=chatgpt.com`), mở link bằng trình duyệt ngoài, đẩy Voice Mode ra loa ngoài Media, mở khóa Developer Settings và **trình duyệt cờ Statsig thời gian thực**.
- **Dọn gọn & Giao diện:** Ẩn quảng cáo, popup nâng cấp Plus/Go, gợi ý câu hỏi tiếp theo, gợi ý mở đầu, mục thừa thanh bên, cảnh báo miễn trừ, nhắc cập nhật/đánh giá Play Core; **AMOLED Dark Theme Studio** (`#000000` / Midnight Navy / Obsidian), ép **120Hz+**, toàn màn hình Immersive, tỉ lệ cỡ chữ riêng (80–140%), khóa/xoay hướng, giữ sáng màn hình, nhấn Back 2 lần để thoát, tắt rung + `SafeVibrator`, phông chữ UI & Monospace tùy chỉnh và đổi tên app.
- **Quyền riêng tư & Hệ thống:** Chặn Sentry/Datadog/Segment/Bitdrift/OAI Analytics/`AD_ID`, mặc định chat tạm thời, bảo vệ chụp màn hình (`FLAG_SECURE` đồng bộ cả Activity & Dialog), **khóa sinh trắc học / PIN**, giả lập vùng/múi giờ, bỏ qua SSL Pinning, gỡ quyền Camera/Mic/Vị trí/Danh bạ, hạ `minSdkVersion`, nhân bản gói (`ChatGPT X0R`), hỗ trợ **GmsCore / MicroG-RE**, giả mạo chữ ký & nguồn cài Play Store.

### SoundCloud (33 bản vá)

Xem tài liệu kỹ thuật tại [`docs/soundcloud/`](docs/soundcloud/TEST_MATRIX.md):
- **Cài đặt & Phòng thu Âm thanh (`SoundCloud X0R`):** Menu song ngữ trong Cài đặt SoundCloud (`zaxor-soundcloud://settings`), **Software EQ 10 băng tần** (14 preset phòng thu), Preamp (`-18..+18 dB`), Bass Boost, Schroeder Reverb, chuẩn hóa âm lượng **ITU-R BS.1770 (`-14 LUFS`)**, cân bằng trái/phải, Mono Downmix, Stereo Width và giới hạn âm lượng bảo vệ tai.
- **Phát nhạc & Android Auto:** Chỉnh tốc độ (`0.5x–2.0x`) + pitch-link, chuyển bài mượt (`Crossfade 2s–8s`), **Hẹn giờ tắt nhạc vòng tròn (`Sleep Timer`)**, phát nhạc song song app khác (vẫn tự dừng khi có cuộc gọi), tự dừng khi rút tai nghe/Bluetooth, **Android Auto SDUI Home + hàng đợi Up Next**, quản lý bộ đệm ExoPlayer tối đa 20 GB, sửa thứ tự hàng đợi `Play next`, ẩn bình luận nổi, sửa ảnh bìa thông báo Android 13+ và chống ngắt dịch vụ nền Android 14–17.
- **Giao diện, Việt hóa & Hệ thống:** Việt hóa toàn diện + dịch nhãn SDUI trực tiếp, thanh điều hướng **Liquid Glass AGSL** (Android 13+), chủ đề **AMOLED** đen tuyền, **Material You**, đổi màu sóng nhạc theo mã hex, trình phát bìa vuông Whole Cover, tùy biến tab dưới, lọc Repost, giao diện mượt 120Hz, khôi phục Top Fans, widget tim đổi màu theo bìa nhạc, thống kê nghe nhạc 100% cục bộ, làm sạch link tracking, tối ưu pin, giữ sáng màn hình + lọc đêm, đổi tên app (`SoundCloud X0R`) và hạ `minSdkVersion`.

### Netflix (30 bản vá)

- **Cài đặt & Chống kiểm tra (`Netflix X0R`):** Nhúng banner song ngữ trực tiếp vào **Cài đặt ứng dụng** gốc (kèm lối tắt & `zaxor-netflix://settings`), vượt bảo vệ chống chỉnh sửa (`libnfkill.so` / tamper protection), chặn ép cập nhật, chặn telemetry/analytics, ẩn định danh thiết bị & VPN, tùy chọn gỡ `FLAG_SECURE` cho phép chụp ảnh màn hình giao diện và tùy chọn bỏ qua SSL pinning (giữ nguyên 3 chứng chỉ gốc `@raw/*`).
- **Chặn quảng cáo & Giao diện:** Bỏ qua quảng cáo video, ẩn quảng cáo khi tạm dừng (`Pause ads`), ẩn hàng Games, **dọn sạch rác Trang chủ (Billboard / Sắp ra mắt / Top 10 / Clips)**, tùy biến/gỡ tab điều hướng dưới, chủ đề tối AMOLED, mở khóa **Danh mục thể loại ẩn (`Hidden categories`) & Surprise Me**, bật chia đôi màn hình đa cửa sổ và đổi tên app.
- **Trình phát nâng cao:** Tự động bỏ qua Intro & Recap, bỏ qua hộp thoại *"Bạn vẫn đang xem chứ?"*, tắt tự động phát, tắt giới hạn thời gian tạm dừng, giữ phát nền (`Background playback`), bật **Picture-in-Picture** mọi lúc, giữ độ sáng màn hình, tôn trọng khóa xoay màn hình, tùy chỉnh bước tua đúp (`Double-tap seek`), tùy chỉnh tốc độ nhấn giữ (`Hold-to-speedup`), **vuốt dọc chỉnh Độ sáng / Âm lượng (kiểu MX Player)**, **ép mở Codec AV1 / HDR10 / Dolby Vision / AV1 HDR10+**, **tối ưu tải phim Offline & âm thanh đa kênh** và giữ sáng màn hình kèm hẹn giờ tắt.

### Tự biên dịch từ mã nguồn

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test :extensions:maps:test :extensions:chatgpt:test :extensions:soundcloud:test :extensions:netflix:test
```

Tệp gói `.mpp` được xuất tại `patches/build/libs/patches-*.mpp`.

### Giấy phép & Ghi nhận

Dự án được phát hành theo giấy phép [GNU General Public License v3.0](LICENSE). Xem tệp [NOTICE](NOTICE) để biết chi tiết điều khoản 7c của Morphe và ghi nhận các dự án nguồn mở đóng góp.

---

<a id="en"></a>

## English

**KazeXor Patches** is an open-source, 100% non-root multi-app Android patch suite compatible with **Morphe**, covering **6 apps**: **Locket Widget**, **Zalo**, **Google Maps**, **ChatGPT**, **SoundCloud**, and **Netflix**. Every app ships with an integrated bilingual (**Vietnamese / English**) in-app settings hub featuring live toggles, diacritic-insensitive search, global **Master Pause**, and portable JSON backup/restore.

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
| **ChatGPT** | `ChatGPT X0R` | `com.openai.chatgpt` | `1.2026.335`, `1.2026.328` | Universal `.apkm` |
| **SoundCloud** | `SoundCloud X0R` | `com.soundcloud.android` | `2026.12.03-release`, `2026.11.20`, `2026.11.02` | Universal `.apkm` |
| **Netflix** | `Netflix X0R` | `com.netflix.mediaclient` | `9.95.0` (`74918`), `9.94.0`, `9.93.0`, `9.92.0` | Universal `.apkm` |

### Locket Widget (88 Patches)

See [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md) for full engineering details:
- **Settings, Analytics & Diagnostics (`Locket X0R`):** Bilingual bottom-sheet settings hub, JSON backup/restore, live **Cache Manager**, offline **Locket Wrapped Analytics** (Top 10 Friends leaderboard, streak, peak hour & `1080×1080` share card export), **Firebase Remote Config Explorer**, `locket.cam` lookup, and diagnostic logs.
- **Gold, Themes & Performance:** Unlock **Locket Gold**, Gold ring/badge, **35-Icon App Icon Studio** (live launcher switcher with anti-reset lock), **AMOLED pitch-black (`#000000`) & 6 curated dark backdrop palettes**, **Monthly Rewind 24/7**, **120Hz/90Hz refresh lock**, 120Hz FlashList, **iOS-smooth History & archive boost** (5,000-photo 90-day archive, 24× OkHttp parallel downloads, 768 MiB Glide disk cache, `<0.1ms` App Check token fast-fail), selectable start tab, frosted blur, and custom app name.
- **Camera Studio Pro, GPU Video & Media:** 15 live GPU camera filters + **Media3 GPU video color grading (`uRgbMatrix`), Retro Date Stamp (`OverlayEffect`) & No-Crop video fit** (with `TextureView` in-window playback), **hardware EV (`-2.0..+2.0`), animated golden Tap-to-Focus reticle & Dual-Lens front/back filter presets**, **Black Pro-Mist 1/8–1/2 bloom, Leica red-dot / 35mm Kodak film frames & Photobooth Collage Studio (`2×2 / 1×2 / 4-Strip / Polaroid Duo` 1440px)**, restored live & **custom Weather / Location overlay spoofer (8 world presets)**, 1440px+ 92% photos, `FHD_4_3` fast capture, auto-save sent moments, **deduplicated VIP Friends incoming auto-archiver (`DCIM/Locket/VIP`)**, always-on torch, selfie screen flash, live mic toggle, Vietnamese & custom caption presets, and **bulk save moments**.
- **Privacy & Security:** Persistent **Anti-unsend**, **biometric/PIN App & Chat lock**, notification & recents privacy shields, per-friend feed & notification mute, full chat exporter, Ghost Mode, reCAPTCHA bypass, Firebase `X-Android-Cert` spoofing, ad removal, and telemetry disabling.

### Zalo (65 Patches)

See [`docs/zalo/`](docs/zalo/) for full research and test matrices:
- **Privacy & Anti-Recall:** Keep recalled messages & photos (`Đã thu hồi` / `Recalled`), Read-only chats, hide Story views (`1343`/`1356`), hide typing, hide read & delivery receipts (with in-chat and notification mark-as-read actions), private online status, conversation protection bypass, **Message Shield**, **local Notification History**, confirm before sticker send, and full telemetry/`AD_ID` removal.
- **Ad-Free & Customization:** Remove Feed, Messages, Zalo Video, sponsored, and offline ads; hide zStyle/zBusiness, OA accounts, Media/Business boxes, Feed Video section, friend & sticker suggestions; mute `@All`; filter promo notifications; customize navigation tabs, Liquid glass nav bar & menus, 5-color animated avatar comet border, true-black AMOLED theme, custom accent, icon, font, and sounds.
- **Media, Backup, Messaging & Calls:** Download all media (with JPEG XL → JPEG conversion), send original-quality photos, 1080p 8 Mbps 60 fps outgoing video, keep expired media, **complete Google Drive backup via microG** (photo backup unlock, no age limit, 1h–24h interval), 1-1 & group audio/video call recording, `Aa` rich text formatting, exact timestamps, keep screen awake in chat, Chat heads (with Mini Chat camera fix), hardened **JSON Settings Backup**, `ZVault`, clone package (`Zalo X0R`), `libnative_utils.so` fix, and Bug log ([`feedback-worker/`](feedback-worker/DEPLOY.md)).

### Google Maps (64 Patches)

See [`docs/maps/PATCH_CATALOG.md`](docs/maps/PATCH_CATALOG.md):
- **Bilingual Customization Hub (`Zaxor Maps`):** Accessible from the Account sheet, with allowlisted JSON backup/restore (excludes API keys, proxy credentials, and emails), safe reset, and live hook diagnostics.
- **UI, Ad-Free & Privacy:** AMOLED Black theme, Light map on dark UI, **120 Hz** unlock, Rectangle shapes, map region override, keep screen awake, disable haptics, draggable **Live GPS Speed & Compass HUD** (zero overlay permissions), block promoted pins & sponsored search results, hide Gemini AI summaries, suppress screenshot share popup, clean shared links, **direct HTTPS `maps.app.goo.gl` short-link expansion without Play Services**, **Play Protect uncertified-device lockout fix**, remove 11 invasive permissions, block telemetry, and fail-closed HTTP Proxy.
- **Navigation, Voice & Safety:** Conflict-free **VoiceSynthesisRouter** (**ElevenLabs AI** → **System TTS** → **Stock**), **TTS startup warmup & synthesized street-name preference**, **selectable navigation audio channel (BYD stream 14 / Alarm / Notification / Voice Call / Stock)**, zoom buttons, keep all map icons & 3D navatar across all modes, PiP & Android 15/16 Live Update toggles, elevated nav buttons, Pixel Power Saving mode, modded YouTube Music & Android Auto media support, speeding chime, **OSM** cameras, **Blitzer.de** mobile traps, **Flock ALPR** (+ BRouter avoidance), and Waze/Flitsmeister alert feeds.
- **Offline & Android Auto:** 100% on-device Offline Saved Places & Timeline (KML, Google Takeout `.zip`, GPX), unlimited resizable Offline Maps, Home & Work chips, **Native Android Auto** projection for Google AA & community hosts, unrestricted travel modes + two-wheeler default, plus opt-in **microG-RE** (with `ActivityResultRegistry` crash guard), **BYD EV** (battery/range card + dead-reckoning IMU sensors), **EV arrival battery pill**, **Find Hub**, **Ditto 3D**, and **Pokémon GO auto-catcher**.

### ChatGPT (40 Patches)

See [`docs/chatgpt/PATCH_CATALOG.md`](docs/chatgpt/PATCH_CATALOG.md):
- **Settings & Productivity (`ChatGPT X0R`):** Native Settings row + `zaxor-chatgpt://settings` shortcut, 4-format chat export (`.md`, `.html`, `.json`, `.txt`), bulk backup, offline SQLite chat search, code-block extractor, local stats, bilingual Prompt Library, plain-text copy, tracking URL cleaner, external browser routing, Voice Mode media speaker routing, Developer Settings, and **live Statsig feature-flag explorer**.
- **Declutter & Display:** Hide ads, Plus/Go upsells, follow-up & starter prompts, sidebar clutter, disclaimers, and Play Core update/review nags; **AMOLED Dark Theme Studio** (`#000000` / Midnight Navy / Obsidian), **120Hz+**, Immersive fullscreen, custom font scale (80–140%), orientation control, keep screen awake, double-back to exit, haptic silencer + `SafeVibrator`, custom UI & Monospace fonts, and custom app name.
- **Privacy & Integrity:** Block Sentry/Datadog/Segment/Bitdrift/OAI Analytics/`AD_ID`, temporary chats by default, full `FLAG_SECURE` screen-capture shield (Activities & Dialogs), **biometric/PIN App Lock**, region/timezone spoofing, SSL Pinning bypass, optional mic/camera/location permission stripping, lower `minSdkVersion`, side-by-side package cloning (`ChatGPT X0R`), **GmsCore / MicroG-RE**, signature & Play Store install-source spoofing.

### SoundCloud (33 Patches)

See [`docs/soundcloud/TEST_MATRIX.md`](docs/soundcloud/TEST_MATRIX.md):
- **Settings & Audio Studio (`SoundCloud X0R`):** Bilingual Compose Settings row (`zaxor-soundcloud://settings`), **10-band Software Biquad EQ** (14 studio presets), Preamp (`-18..+18 dB`), Bass Boost, Schroeder Reverb, **ITU-R BS.1770 Loudness Normalizer (`-14 LUFS`)**, Stereo Balance, Mono Downmix, Stereo Width, and Safe Volume Ceiling.
- **Playback & Android Auto:** Speed (`0.5x–2.0x`) + pitch-link, smooth cubic crossfade (`2s–8s`), circular **Sleep Timer** dial, play along with other apps (still pauses for calls), auto-pause on headset disconnect, **Android Auto SDUI Home + Up Next queue**, ExoPlayer stream cache manager (up to 20 GB), FIFO `Play next` queue ordering, hide floating comments, Android 13+ notification artwork fix, and Android 14–17 foreground service guard.
- **Localization, Themes & System:** Full Vietnamese localization + live SDUI translation, opt-in AGSL **Liquid Glass** tab bar & mini-player (Android 13+), **AMOLED** dark theme, **Material You**, custom hex waveform color, Whole Cover player, customizable bottom tabs, Feed repost filter, 120Hz Smooth UI, Top Fans restore, dynamic cover-tinted widget heart, private local listening stats, URL tracking cleaner, battery optimization, night dimmer, custom app name (`SoundCloud X0R`), and lower `minSdkVersion`.

### Netflix (30 Patches)

- **Settings & Integrity (`Netflix X0R`):** Native bilingual entry banner embedded directly inside Netflix's **App Settings** screen (plus launcher shortcuts & `zaxor-netflix://settings`), native tamper protection bypass (`libnfkill.so`), bypass forced updates, block telemetry & analytics, hide device identifiers & VPN, opt-in UI screenshot support (strip `FLAG_SECURE`), and opt-in SSL pinning bypass (preserving Netflix's bundled `@raw/*` root CAs).
- **Ad-Free & Interface:** Skip video ads, hide pause ads, hide Games rows, **declutter Home feed rows (Billboard / Coming Soon / Top 10 / Clips)**, remove/customize bottom nav tabs, AMOLED dark theme, unlock **Hidden categories & Surprise Me**, split-screen multi-window support, and custom app name.
- **Enhanced Playback:** Auto-skip intros & recaps, skip *"Are you still watching?"*, disable autoplay, disable pause timeout, **background playback**, **Picture-in-Picture** always on, keep screen brightness, respect rotation lock, custom double-tap seek step, custom hold-to-speedup rate, **MX-Player-style vertical brightness & volume swipe gestures**, **unlock AV1 / HDR10 / Dolby Vision / AV1 HDR10+**, **multi-channel offline surround & download tweaks**, and keep screen awake with Sleep Timer.

### Building Locally

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test :extensions:maps:test :extensions:chatgpt:test :extensions:soundcloud:test :extensions:netflix:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

### License & Attributions

Licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for Morphe section 7c compliance and full third-party attributions.
