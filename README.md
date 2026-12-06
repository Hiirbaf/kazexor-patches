# KazeXor Patches

[Tiếng Việt](#vi) · [English](#en) · [Danh sách bản vá (`PATCHES.md`)](PATCHES.md) · [Releases](https://github.com/k4z3x0r/kazexor-patches/releases)

Bộ bản vá mã nguồn mở đa ứng dụng dành cho Android, tương thích với **Morphe** — hiện hỗ trợ **Zalo (`26.12.01`)** và **Locket Widget (`1.247.3` / `1.247.1`)** với menu cài đặt tích hợp trực tiếp trong ứng dụng.

<a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

<!-- PATCHES_START -->
> **[v1.3.0](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.3.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**228 patches** across **4 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.google.android.apps.maps" width="24" height="24" align="absmiddle" alt=""> [**Google Maps**](PATCHES.md#google-maps-comgoogleandroidappsmaps) | 58 | `26.47.00.1022347503` | [`com.google.android.apps.maps`](https://play.google.com/store/apps/details?id=com.google.android.apps.maps) |
| 2 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 80 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 3 | <img src="https://publicmetadata.co.uk/com.netflix.mediaclient" width="24" height="24" align="absmiddle" alt=""> [**Netflix**](PATCHES.md#netflix-comnetflixmediaclient) | 25 | `9.95.0 build 3 74918`, `9.94.0 build 2 74816`, `9.93.0 build 8 74808`, `9.92.0 build 9 74772` | [`com.netflix.mediaclient`](https://play.google.com/store/apps/details?id=com.netflix.mediaclient) |
| 4 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 65 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
<!-- PATCHES_END -->

---

<a id="vi"></a>

## Tiếng Việt

**KazeXor Patches** tập trung vào trải nghiệm sử dụng sạch, bảo mật quyền riêng tư và tối ưu hiệu năng cho các ứng dụng Android trên nền tảng **Morphe**. Cả **Zalo** và **Locket Widget** đều đi kèm màn hình cài đặt riêng ngay trong ứng dụng, cho phép bật/tắt phần lớn tính năng trực tiếp mà không cần vá lại tệp cài đặt.

### Cài đặt qua Morphe Manager

1. Nhấn nút **Add to Morphe** ở đầu trang, hoặc vào **Morphe Manager → Sources → `+`** và thêm thủ công:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Sử dụng đúng tệp cài đặt gốc (Google Play / APKMirror) theo bảng dưới đây rồi tiến hành vá:

| Ứng dụng | Package | Phiên bản khuyến nghị | Định dạng gói |
| :--- | :--- | :--- | :--- |
| **Google Maps** | `com.google.android.apps.maps` | `26.47.00.1022347503` (`1068892333`) | `arm64-v8a` split `.xapk` / `.apkm` |
| **Zalo** | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Locket Widget** | `com.locket.Locket` | `1.247.3` (`636`), hỗ trợ thêm `1.247.1` | Universal `.apkm` |

### Google Maps (58 bản vá — 100% Non-Root)

Xem tài liệu kỹ thuật đầy đủ tại [`docs/maps/`](docs/maps/PATCH_CATALOG.md):
- **Trung tâm tùy chỉnh song ngữ (`Tùy chỉnh Zaxor Maps`):** Truy cập trực tiếp từ menu Tài khoản (`Customization`), chuyển đổi tức thì **Tiếng Việt / English / Tự động**, tìm kiếm cài đặt không dấu, công tắc **Tạm dừng toàn bộ (`Master Pause`)**, **Sao lưu/Khôi phục JSON** (allowlist nghiêm ngặt, tự loại bỏ khóa API, proxy và email tài khoản), **Đặt lại mặc định an toàn** và **Chẩn đoán hook trực tiếp**.
- **Giao diện, Quảng cáo & Quyền riêng tư:** Chủ đề đen AMOLED, Bản đồ sáng trên nền tối, mở khóa **120 Hz**, bo góc vuông, vùng bản đồ, **Giữ màn hình luôn sáng**, **Tắt rung phản hồi**, **HUD tốc độ & la bàn GPS nổi** (không cần quyền phủ màn hình), ẩn ghim quảng cáo & kết quả tài trợ (lọc cả oneof case 5 & case 10), ẩn tóm tắt Gemini AI, chặn popup chụp màn hình, **làm sạch link chia sẻ Maps** (`g_st`, `entry`, `coh`, `utm_*`), gỡ 11 quyền xâm phạm, chặn telemetry và HTTP Proxy chống rò rỉ.
- **Điều hướng, Giọng nói & An toàn giao thông:** Bộ định tuyến giọng nói không xung đột (**ElevenLabs AI** → **System TTS** → **Google Maps gốc**), nút zoom `+/−`, hiện đủ biểu tượng & xe 3D ở mọi phương tiện, số lượng đánh giá khi tìm đường, bật/tắt **Hình trong hình (PiP)**, tắt **Live Update** Android 15/16, nâng cụm nút điều hướng phải (tùy chỉnh dp trực tiếp), **Chế độ siêu tiết kiệm pin Pixel**, hỗ trợ **YouTube Music mod (Morphe/ReVanced/RVX)** & mọi ứng dụng nghe nhạc Android Auto (`<queries>` chuẩn, không dùng `QUERY_ALL_PACKAGES`), chuông quá tốc độ, camera tốc độ **OSM**, bẫy tốc độ lưu động **Blitzer.de**, **Flock ALPR** (+ định tuyến tránh qua BRouter) và nhận cảnh báo Waze/Flitsmeister.
- **Ngoại tuyến, Android Auto & Tiện ích mở rộng:** Lưu địa điểm & Lịch sử cục bộ 100% trên máy (nhập/xuất KML, Google Takeout `.zip`, GPX), tải bản đồ ngoại tuyến gỡ giới hạn kéo cạnh, lối tắt nhanh **Nhà & Cơ quan**, gợi ý tìm kiếm nhãn cục bộ, **Android Auto gốc** cho mọi host cộng đồng (DriveDeck/Gearslip/AARE…), mở khóa mọi chế độ di chuyển + chế độ xe máy 2 bánh & chống crash `CarConnectionHandler`, kèm các bản vá tùy chọn: **microG-RE**, **BYD EV pin & tầm hoạt động**, **Find Hub trên Android Auto**, **Ditto 3D** và **Pokémon GO auto-catcher**.

### Locket Widget (80 bản vá)

#### Cài đặt, Sao lưu & Chẩn đoán
- **Cài đặt song ngữ (`Cài đặt Zaxor Locket`):** Giao diện bottom sheet theo phong cách Locket, chuyển đổi Tiếng Việt / English / Tự động tức thì, tìm kiếm không dấu, công tắc tạm dừng tổng (`Master Pause`), **sao lưu/khôi phục JSON cài đặt**, **trình dọn dẹp bộ nhớ đệm trực tiếp (`Cache Manager`)**, **Firebase Remote Config Explorer**, tra cứu trang công khai (`locket.cam`) và xuất nhật ký lỗi.
- **Mạng & Tiện ích:** Tự giả mạo chứng chỉ ký Firebase (`X-Android-Cert`), giữ màn hình sáng (`FLAG_KEEP_SCREEN_ON`), tùy chỉnh chu kỳ làm mới Widget & mở ẩn danh, **Widget màn hình chính tối giản (`Clean minimal widget`)**, tắt nhắc nhở chuỗi Streak, bỏ qua yêu cầu cập nhật bắt buộc, vượt cổng reCAPTCHA, tùy chọn bỏ qua SSL pinning và gỡ lỗi dung lượng tải lên.

#### Gold, Giao diện & Hiệu năng
- Mở khóa **Locket Gold**, viền avatar Gold, huy hiệu Gold cục bộ và **Monthly Rewind 24/7**.
- **Tăng tốc Lịch sử mượt như iOS (`iOS-smooth History & archive boost`):** Lưu cục bộ 5.000 ảnh / 90 ngày, tăng gấp 3 lần cỡ trang History V4, cache hồ sơ bạn bè 7 ngày (cho danh sách trên 100 bạn), tải CDN OkHttp song song 24 luồng, tăng Glide disk cache lên 768 MiB và ngắt nhanh (`<0.1ms`) token App Check để loại bỏ độ trễ 600–900ms.
- **Khóa tần số quét cao `120Hz` / `90Hz` (`High refresh rate`)**, thư viện FlashList 120Hz, chọn tab khởi động mặc định (`Camera` / `Lịch sử` / `Chat`), làm mờ nền kính (`Frosted blur`), tắt rung phản hồi, ẩn lời nhắc nâng cấp / mời bạn bè và tùy chọn đổi tên ứng dụng.

#### Camera Studio Pro & Media
- **Studio Pro — Bộ lọc màu, Film Analog, Khung ảnh & Dấu ngày (`Live camera filters` & `Retro date stamp`):** Giả lập film Portra / Kodak Gold / Fuji Superia / Cinestill / B&W, nhiễu hạt `BitmapShader`, khung Polaroid / Cinema Matte và dấu ngày cổ điển không trùng lặp.
- **Khôi phục nhãn Thời tiết & Vị trí:** Thay thế lời gọi bị Play Integrity / App Check chặn bằng nguồn Thời tiết dự phòng (MET Norway / wttr.in / Open-Meteo) và tìm kiếm địa điểm OpenStreetMap.
- **Chất lượng & Tác vụ chụp:** Ảnh 1440px+ (92%), giới hạn độ phân giải camera `FHD_4_3`, chụp dự phòng siêu tốc, ép định dạng JPEG khi tải lên, tải ảnh thư viện không cắt viền (`No-crop gallery fit`), tự động lưu ảnh vừa gửi vào thư viện (`Auto-save sent moments`), đèn pin bật liên tục (`Always-on torch`), đèn màn hình selfie (`Selfie screen flash`), video 1080p kéo dài thời lượng, kiểm soát tự phát & tiết kiệm dữ liệu video, tải video từ thư viện, xem trước thư viện ảnh trên camera chính, xoay hướng camera, nút tăng sáng chụp đêm 1 chạm, nút bật/tắt micro trực tiếp (tự cấp quyền `RECORD_AUDIO`) và giữ nguyên chất lượng video vuông không nén lại.
- **Chú thích & Tiện ích chụp:** Bộ mẫu chú thích tiếng Việt + 8 mẫu trang trí + **trình tạo & lưu mẫu chú thích riêng (`Custom Captions`)**, mở khóa toàn bộ nhãn chú thích 24/7, bỏ giới hạn độ dài chú thích, lưới bố cục camera, zoom bằng phím âm lượng & hẹn giờ, tùy chỉnh mốc chạm zoom, tắt tiếng màn trập, mặc định camera sau, chụp nhanh, chống lật gương camera trước, tối ưu dựng hình camera, chống bấm đúp màn trập, xóa watermark khi chia sẻ, lưu từng khoảnh khắc và **tải hàng loạt khoảnh khắc (`Bulk save moments`)**.

#### Bảng tin, Lịch sử & Bảo mật nâng cao
- **Chống thu hồi (`Anti-unsend`):** Lưu giữ bền vững tin nhắn DM và Nhóm khi đối phương thu hồi.
- **Khóa bảo mật & Khiên quyền riêng tư:** **Khóa sinh trắc học / PIN cho Ứng dụng & Chat (`App & chat lock`)** kèm xác thực thao tác nhạy cảm, **Khiên ẩn nội dung thông báo đẩy (`Notification privacy shield`)**, **Ẩn màn hình Locket trong Đa nhiệm (`Recents privacy shield`)**, **tắt tiếng bảng tin & thông báo theo từng bạn bè (`Local friend mute` & `Friend notification mute`)** và **xuất toàn bộ lịch sử trò chuyện (`Chat export`)**.
- **Thu hồi & Xóa mở rộng:** Hỗ trợ thu hồi trong Nhóm, bỏ giới hạn 24 giờ và cho phép xóa mục trong Lịch sử.
- **Chế độ ẩn danh (`Ghost Mode`):** Ẩn trạng thái đã xem Locket và đã đọc Chat kèm nút đánh dấu thủ công.
- **Khác:** Hiển thị username trong danh sách bạn bè, ẩn gợi ý kết bạn / tooltip QR & username / banner Rollcall, mốc thời gian chính xác, tùy chỉnh emoji cảm xúc nhanh, sửa lỗi cảm xúc trong Lịch sử, mở khóa Catch Up, mở khóa mã QR 3D & trình quét, nhấn giữ sao chép chú thích, xem & lưu avatar độ phân giải gốc, ẩn cảnh báo chụp/quay màn hình, xuất dữ liệu tài khoản & sao chép liên kết, chặn quảng cáo và tắt toàn bộ tracking/analytics.

> Xem báo cáo kỹ thuật, ma trận kiểm thử trên thiết bị thật và sổ theo dõi tác vụ Locket tại [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md) và [`docs/locket-task-registry.json`](docs/locket-task-registry.json).

### Zalo (57 bản vá)

#### Quyền riêng tư & Chống thu hồi
- **Giữ tin nhắn đã thu hồi** *(bật mặc định):* Giữ lại tin nhắn và hình ảnh bị thu hồi kèm nhãn đỏ (`Đã thu hồi` / `Recalled`) trên bong bóng chat và chân media.
- **Khóa cuộc trò chuyện chỉ đọc (`Read-only chats`):** Nhấn giữ cuộc trò chuyện để khóa chế độ chỉ đọc, tránh gửi nhầm tin nhắn, cảm xúc hoặc gọi nhầm.
- **Ẩn trạng thái hoạt động:** Ẩn lượt xem Story (chặn gói socket `1343`/`1356`), ẩn đang soạn tin (`SendTypingUseCase` 1-1 & nhóm), ẩn Đã xem (kèm nút đánh dấu đã đọc trong chat và trên thông báo), ẩn Đã nhận và xem trạng thái trực tuyến ẩn danh.
- **Vượt bảo vệ & Chặn theo dõi:** Cho phép chụp/quay màn hình, sao chép, chuyển tiếp và lưu media trong đoạn chat được bảo vệ; gỡ quyền `AD_ID`, chặn Crashlytics, bật Adtima LAT và loại bỏ AdMob/DFP/IMA.

#### Chặn quảng cáo & Giao diện
- **Chặn quảng cáo toàn diện** *(bật mặc định):* Ẩn quảng cáo Nhật ký, Tin nhắn, Zalo Video, bài tài trợ và quảng cáo ngoại tuyến (Stories, Cộng đồng, Adtima).
- **Dọn gọn Tin nhắn & Thông báo:** Ẩn zStyle & zBusiness, ẩn + tự tắt tiếng tài khoản OA, ẩn Hộp Media, ẩn Hộp Kinh doanh, tắt tiếng thông báo `@All`, lọc thông báo khuyến mãi và tùy chọn bật thông báo người lạ.
- **Tùy biến giao diện:** Ẩn và sắp xếp lại thanh điều hướng, lưới danh bạ gần đây 5×2 trong Tìm kiếm, thanh điều hướng kính lỏng (`Liquid glass`), menu cuộc trò chuyện dạng kính, viền sao chổi avatar động 5 màu, chủ đề tối AMOLED đen tuyền, đổi màu nhấn, biểu tượng, phông chữ và âm thanh.

#### Media, Sao lưu, Nhắn tin & Cuộc gọi
- **Media chất lượng cao:** Tải ảnh đại diện/ảnh bìa, Story, Zalo Video (MP4 + ghép HLS), video Nhật ký và ảnh bài viết (tự chuyển JPEG XL → JPEG); gửi ảnh gốc, ép video gửi đi lên 1080p 8 Mbps 60 fps và giữ quyền truy cập media hết hạn.
- **Sao lưu Google Drive đầy đủ:** Hỗ trợ sao lưu Drive qua microG (bao gồm sao lưu ảnh), gỡ giới hạn tuổi media, bỏ qua quyền Danh bạ khi dùng Drive và tùy chỉnh chu kỳ tự sao lưu (`1h` / `3h` / `6h` / `12h` / `24h`).
- **Cuộc gọi & Nhắn tin:** Ghi âm và ghi hình cuộc gọi 1-1 (native) & nhóm (WebRTC) kèm tùy chọn tự ghi/tự gửi, ẩn thông báo kết thúc cuộc gọi, tùy chọn sửa âm lượng gọi video, định dạng văn bản `Aa`, bộ chọn cảm xúc, tin nhắn nhanh không giới hạn, tùy chỉnh số dòng khung nhập tin, bong bóng chat (`Chat heads`) và mở liên kết bằng trình duyệt ngoài.
- **Tiện ích hệ thống & Gỡ lỗi:** Sao lưu/khôi phục cài đặt JSON qua SAF (lọc bỏ toàn bộ khóa riêng tư theo tài khoản/đoạn chat và bảo vệ vòng đời `Fragment`), kho tệp chat `ZVault`, thời gian ân hạn mật khẩu, nhân bản gói, đổi trình chọn ảnh, sửa chữ ký `libnative_utils.so` (`arm64-v8a`) và nhật ký lỗi kèm cổng phản hồi 1 chạm tùy chọn ([`feedback-worker/`](feedback-worker/DEPLOY.md)).

### Tự biên dịch từ mã nguồn

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test
```

Tệp gói `.mpp` được xuất tại `patches/build/libs/patches-*.mpp`.

### Giấy phép & Ghi nhận

Dự án được phát hành theo giấy phép [GNU General Public License v3.0](LICENSE). Xem tệp [NOTICE](NOTICE) để biết chi tiết điều khoản 7c của Morphe và ghi nhận các dự án nguồn mở đóng góp.

---

<a id="en"></a>

## English

**KazeXor Patches** is an open-source multi-app Android patch suite compatible with **Morphe**, currently covering **Zalo (`26.12.01`)** and **Locket Widget (`1.247.3` / `1.247.1`)**. Both apps include dedicated in-app settings menus so most privacy, ad-blocking, media, and performance features can be toggled live without re-patching.

### Installation (Morphe Manager)

Click **Add to Morphe** at the top of this page, or add the repository manually in **Morphe Manager → Sources → `+`**:

```text
https://github.com/K4Z3X0R/kazexor-patches
```

| App | Package | Recommended Version | Bundle Format |
| :--- | :--- | :--- | :--- |
| **Google Maps** | `com.google.android.apps.maps` | `26.47.00.1022347503` (`1068892333`) | `arm64-v8a` split `.xapk` / `.apkm` |
| **Zalo** | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Locket Widget** | `com.locket.Locket` | `1.247.3` (`636`); also supports `1.247.1` | Universal `.apkm` |

### Google Maps (58 Patches — 100% Non-Root)

See full technical docs in [`docs/maps/`](docs/maps/PATCH_CATALOG.md):
- **Bilingual Customization Hub (`Zaxor Maps Customization`):** Opened directly from Maps' Account Sheet (`Customization`), with live **Vietnamese / English / Auto** switching, diacritic-insensitive search, global **Master Pause**, **Allowlisted JSON Settings Backup/Restore** (strictly excludes API keys, proxy credentials, and account emails), **Safe Reset to Defaults**, and **Live Diagnostics**.
- **UI, Ad-Free & Privacy:** AMOLED Black theme, Light map on dark UI, **120 Hz** refresh rate unlock, Rectangle shapes, Map region override, **Keep screen awake**, **Disable UI haptics**, draggable **Live GPS Speed & Compass HUD** (zero overlay permissions), promoted pins & sponsored search row blocking (both oneof case 5 & case 10), Gemini AI summary hiding, screenshot share popup suppression, **Clean shared Maps links** (`g_st`/`entry`/`coh`/`utm_*` stripping), invasive permission & telemetry removal, and fail-closed HTTP Proxy.
- **Navigation, Voice & Safety:** Conflict-free **VoiceSynthesisRouter** (**ElevenLabs AI** → **System TTS** → **Stock Maps**), navigation zoom controls, keep all map icons & 3D navatar across all travel modes, review counts in nav search, live **Picture-in-Picture (PiP)** & **Android 15/16 Live Update** toggles, elevated right nav buttons (live dp height), **Pixel Power Saving mode**, modded **YouTube Music** & any Android Auto media app (scoped `<queries>`, zero `QUERY_ALL_PACKAGES`), speeding chime, **OSM** speed cameras, **Blitzer.de** live mobile traps, **Flock ALPR** (+ BRouter avoidance), and third-party Waze/Flitsmeister alert feeds.
- **Offline, Android Auto & Opt-In Extras:** 100% on-device Offline Saved Places & local Timeline (KML, Google Takeout `.zip`, GPX), unlimited resizable Offline Maps, **Home & Work** quick chips, on-device **Label search suggestions**, **Native Android Auto** projection for Google AA & community hosts, unrestricted travel modes + two-wheeler default & `CarConnectionHandler` crash guard, plus opt-in **microG-RE**, **BYD EV battery/range**, **Find Hub on Android Auto**, **Ditto 3D**, and **Pokémon GO auto-catcher**.

### Locket Widget (80 Patches)

#### Settings, Backup & Diagnostics
- **Bilingual Settings (`Cài đặt Zaxor Locket`):** Locket-styled bottom sheet with live Vietnamese / English / Auto switching, diacritic-insensitive search, master Pause switch, **JSON settings backup & restore**, **live Storage & Cache Manager**, **Firebase Remote Config Explorer**, public profile lookup (`locket.cam`), and diagnostic log export.
- **Network & Utilities:** Self-contained Firebase signing certificate spoofing (`X-Android-Cert`), keep screen awake (`FLAG_KEEP_SCREEN_ON`), widget refresh interval & stealth open, **Clean minimal home widget**, streak/nudge silencer, bypass forced updates, reCAPTCHA gate bypass, opt-in SSL pinning bypass, and opt-in upload size debug.

#### Gold, UI & Performance
- Unlock **Locket Gold**, Gold avatar ring, local Gold badge, and **Monthly Rewind 24/7**.
- **iOS-smooth History & archive boost:** 5,000-photo 90-day local archive, 3× larger History V4 pagination, 7-day friend profile cache (100+ friends), 24× parallel OkHttp CDN downloads, 768 MiB Glide disk cache, and `<0.1ms` App Check token fast-fail eliminating 600–900ms stalls.
- **High refresh rate lock (`120Hz` / `90Hz` / `Max`)**, 120Hz FlashList fast gallery, selectable **Default start tab** (`Camera` / `History` / `Chat`), frosted background blur, disable haptics, hide upgrade & invite prompts, and opt-in custom launcher app name.

#### Camera Studio Pro & Media
- **Studio Pro — Color Grading, Analog Film, Frames & Date Stamps (`Live camera filters` & `Retro date stamp`):** Portra / Kodak Gold / Fuji Superia / Cinestill / B&W film looks, `BitmapShader` tiled grain, Polaroid / Cinema Matte borders, and non-duplicated retro date stamps.
- **Fix Weather & Location overlays:** Restores live Weather (MET Norway / wttr.in / Open-Meteo failover) and OpenStreetMap Location search broken by Play Integrity / App Check on re-signed APKs.
- **Quality & Capture:** 1440px+ 92% photos, VisionCamera `FHD_4_3` photo resolution cap, speed-first photo fallback, force JPEG uploads, **No-crop gallery fit**, **Auto-save sent moments**, **Always-on torch**, **Selfie screen flash**, 1080p extended video, **Video playback & data saver controls**, upload videos from camera roll, camera roll home preview, camera orientation rotation, 1-tap night brightness boost, live microphone toggle (with auto `RECORD_AUDIO` permission), and lossless square video passthrough.
- **Captions & Controls:** **Vietnamese & custom caption presets** (`LocketCustomCaptionsDialog`) plus 8 decorative presets, unlock all caption overlays 24/7, unlimited captions, camera grid overlay, volume zoom & self-timer, custom zoom tap stops, silent shutter, default back camera, faster shutter, unmirror front camera, smooth camera render, double-shutter guard, remove share watermarks, save/share any moment, and **Bulk save moments**.

#### Feed, History & Advanced Privacy
- **Anti-unsend:** Persistently retains retracted DM and Group Chat messages.
- **Biometric Lock & Privacy Shields:** **App & chat biometric/PIN lock** with privileged action gating, **Notification privacy shield** (3-hook lockscreen/always content masking), **Recents privacy shield** (API 33+ `setRecentsScreenshotEnabled(false)`), **Per-friend local feed & notification mute**, and **Chat conversation exporter**.
- **Extended unsend & delete:** Group Chat unsend, no 24-hour limit, and History deletion.
- **Ghost Mode:** Anonymous Locket views and chat reading with manual mark-viewed/read buttons.
- **Additional tools:** Show usernames in friend lists, hide friend suggestions / QR & username tooltips / Rollcall banners, exact timestamps, custom quick reactions, fix History reactions, unlock Catch Up, unlock 3D QR profile & scanner, long-press copy captions, full-res avatar viewer & save, screenshot/recording privacy, account export & copy link, ad removal, and full telemetry/analytics disabling.

> See [`docs/LOCKET_ENGINEERING_REPORT.md`](docs/LOCKET_ENGINEERING_REPORT.md) and [`docs/locket-task-registry.json`](docs/locket-task-registry.json) for full research inventory, forensic audits, real-device acceptance tests, and non-root verification evidence.

### Zalo (57 Patches)

#### Privacy & Anti-Recall
- **Keep recalled messages** *(enabled by default):* Retains recalled messages and photos with a crimson `Đã thu hồi` / `Recalled` badge in chat bubbles and media footers.
- **Read-only chats:** Long-press any conversation to lock it read-only and prevent accidental messages, reactions, or calls.
- **Activity privacy:** Hide Story views (blocks socket packets `1343`/`1356`), hide typing indicators (`SendTypingUseCase` for 1-1 & groups), hide read receipts (with in-chat and notification mark-as-read actions), hide delivery receipts, and view online status privately.
- **Protection bypass & Telemetry removal:** Unblocks screenshots, recording, copying, forwarding, and saving in protected chats; strips `AD_ID`, silences Crashlytics, enforces Adtima LAT, and removes AdMob/DFP/IMA ad networks.

#### Ad-Free & Interface
- **Comprehensive ad blocking** *(enabled by default):* Removes Feed ads, Messages ads, Zalo Video ads, sponsored content, and offline ads (Stories, Community, Adtima).
- **Decluttered inbox & notifications:** Hide zStyle & zBusiness, hide and auto-mute Official Accounts, hide Media Box & Business Box, mute `@All` mentions, filter promo notifications, and opt-in stranger notifications.
- **Customization:** Hide/reorder navigation tabs, 5×2 recent contacts grid in Search, Liquid glass navigation bar & conversation menu, animated 5-color chat avatar comet border, true-black AMOLED dark theme, custom accent color, custom app icon, custom font, and custom sounds.

#### Media, Backup, Chat & Calls
- **Media upgrades:** Download avatars/covers, Stories, Zalo Videos (MP4 + HLS remux), feed videos, and post photos (with automatic JPEG XL → JPEG conversion); send original-quality photos, force outgoing video compression to 1080p 8 Mbps 60 fps, and keep expired media accessible.
- **Google Drive Backup Suite:** Drive backup via microG (including photo backup unlock), remove media backup age limit, bypass Drive Contacts permission, and configurable backup intervals (`1h` / `3h` / `6h` / `12h` / `24h`).
- **Calls & Messaging:** 1-1 (native) and group (WebRTC) audio/video call recording with optional auto-record & auto-send, hide call ended toast, optional video call volume fix, `Aa` rich text formatting, chat reaction picker, unlimited local quick messages, custom composer lines, Chat heads, and open links externally.
- **System & Diagnostics:** Hardened SAF JSON Settings Backup (strips all colon-scoped per-account/per-chat keys and guards `Fragment` lifecycle), optional Chat File Keeper (`ZVault`), passcode relock grace, clone package, Photos picker override, `arm64-v8a` `libnative_utils.so` signature fix, and crash-attributed Bug log with opt-in 1-tap feedback gateway ([`feedback-worker/`](feedback-worker/DEPLOY.md)).

### Building Locally

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

### License & Attributions

Licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for Morphe section 7c compliance and full third-party attributions.
