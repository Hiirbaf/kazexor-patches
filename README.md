# KazeXor Patches

[Tiếng Việt](#vi) · [English](#en) · [Danh sách bản vá (`PATCHES.md`)](PATCHES.md) · [Releases](https://github.com/k4z3x0r/kazexor-patches/releases)

Bộ bản vá mã nguồn mở đa ứng dụng dành cho Android, tương thích với **Morphe** — hiện hỗ trợ **ChatGPT (`1.2026.335`)**, **Zalo (`26.12.01`)** và **Locket Widget (`1.247.3` / `1.247.1`)** với menu cài đặt tích hợp trực tiếp trong ứng dụng.

<a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

<!-- PATCHES_START -->
> **[v1.0.3](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.0.3)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**154 patches** across **3 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.openai.chatgpt" width="24" height="24" align="absmiddle" alt=""> [**ChatGPT**](PATCHES.md#chatgpt-comopenaichatgpt) | 40 | `1.2026.335`, `1.2026.328` | [`com.openai.chatgpt`](https://play.google.com/store/apps/details?id=com.openai.chatgpt) |
| 2 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 57 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 3 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 57 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
<!-- PATCHES_END -->

---

<a id="vi"></a>

## Tiếng Việt

**KazeXor Patches** tập trung vào trải nghiệm sử dụng sạch, bảo mật quyền riêng tư và tối ưu hiệu năng cho các ứng dụng Android trên nền tảng **Morphe**. Cả **ChatGPT**, **Zalo** và **Locket Widget** đều đi kèm màn hình cài đặt riêng ngay trong ứng dụng, cho phép bật/tắt phần lớn tính năng trực tiếp mà không cần vá lại tệp cài đặt.

### Cài đặt qua Morphe Manager

1. Nhấn nút **Add to Morphe** ở đầu trang, hoặc vào **Morphe Manager → Sources → `+`** và thêm thủ công:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Sử dụng đúng tệp cài đặt gốc (Google Play / APKMirror) theo bảng dưới đây rồi tiến hành vá:

| Ứng dụng | Package | Phiên bản khuyến nghị | Định dạng gói |
| :--- | :--- | :--- | :--- |
| **ChatGPT** | `com.openai.chatgpt` | `1.2026.335` (`2633508`), hỗ trợ thêm `1.2026.328` | `arm64-v8a` split `.apks` / `.apkm` |
| **Zalo** | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Locket Widget** | `com.locket.Locket` | `1.247.3` (`636`), hỗ trợ thêm `1.247.1` | Universal `.apkm` |

### ChatGPT (40 bản vá · [Tài liệu kỹ thuật & Kiểm thử](docs/chatgpt/PATCH_CATALOG.md))

#### Cài đặt & Công cụ nhanh (`ChatGPT X0R`)
- **Trung tâm cài đặt song ngữ (`ChatGPT X0R`):** Nhúng trực tiếp vào Cài đặt gốc của ChatGPT cùng lối tắt launcher (`zaxor-chatgpt://settings`), chuyển đổi Tiếng Việt / English / Tự động tức thì, tìm kiếm không dấu, **Tạm dừng tổng (`Master Pause`)**, sao lưu/khôi phục JSON và nhật ký chẩn đoán nội bộ.
- **Công cụ năng suất:** **Xuất đoạn chat 4 định dạng** (`.md`, `.html` kèm CSP, `.json`, `.txt`), **Sao lưu hàng loạt**, **Tìm kiếm lịch sử SQLite cục bộ**, **Trích xuất khối mã nguồn**, **Thống kê chat ngoại tuyến**, **Thư viện Prompt** (10 mẫu Việt/Anh + mẫu cá nhân), **Sao chép văn bản thuần**, **Lọc sạch tham số tracking URL** (`utm_source=chatgpt.com`), **Mở link bằng trình duyệt ngoài**, **Đẩy Voice Mode ra loa ngoài Media**, và **Mở khóa Developer Settings + Trình duyệt cờ Statsig thời gian thực**.

#### Dọn gọn, Giao diện AMOLED & Tiện ích
- **Dọn gọn toàn diện:** Ẩn quảng cáo, ẩn lời mời nâng cấp Plus/Go, ẩn gợi ý câu hỏi tiếp theo, ẩn rác UI/tooltip/khảo sát, ẩn gợi ý mở đầu, ẩn mục phụ thanh bên, ẩn cảnh báo miễn trừ trách nhiệm và chặn nhắc cập nhật/đánh giá Google Play Core.
- **Hiển thị & Trải nghiệm:** **AMOLED Dark Theme Studio** (Đen tuyền `#000000`, Midnight Navy `#050914`, Obsidian `#0A0A0D` cho Jetpack Compose & Window, giữ nguyên Light Mode), **Ép tần số quét 120Hz+**, **Toàn màn hình Immersive**, **Tỉ lệ cỡ chữ riêng (80–140%)**, **Khóa/Xoay hướng màn hình**, **Giữ màn hình sáng**, **Chạm Back 2 lần để thoát**, **Tắt rung phản hồi + SafeVibrator** (15 API chống văng app), cùng tùy chọn **Phông chữ UI & Monospace tùy chỉnh** và **Đổi tên ứng dụng**.

#### Quyền riêng tư, Bảo mật & Hệ thống (100% Non-Root)
- **Quyền riêng tư & Bảo vệ:** Chặn telemetry & tracker (Sentry, Datadog, Segment, Bitdrift, OAI Analytics, `AD_ID`), mặc định **Đoạn chat tạm thời**, **Chặn chụp màn hình (`FLAG_SECURE`)** áp dụng đồng bộ lên Activity & hộp thoại, **Khóa ứng dụng Vân tay / PIN** (`KeyguardManager` fail-closed), giả lập vùng/múi giờ, cùng các bản vá tùy chọn: **Bỏ qua SSL Pinning** (User CA + OkHttp `CertificatePinner`, giữ nguyên xác thực hostname TLS), **Gỡ quyền Camera/Mic**, **Gỡ quyền Vị trí/Danh bạ/Điện thoại**, **Hạ `minSdkVersion` (Android 10/11)**, **Nhân bản gói (`Clone package`)**, **Hỗ trợ GmsCore / MicroG-RE**, **Giả mạo chữ ký** và **Giả mạo nguồn cài đặt Play Store**.

### Locket Widget (57 bản vá)

#### Cài đặt & Chẩn đoán
- **Cài đặt song ngữ (`Cài đặt Zaxor Locket`):** Giao diện bottom sheet theo phong cách Locket, chuyển đổi Tiếng Việt / English / Tự động tức thì, tìm kiếm không dấu, công tắc tạm dừng tổng (`Master Pause`), **Firebase Remote Config Explorer**, tra cứu trang công khai (`locket.cam`) và xuất nhật ký lỗi.
- **Mạng & Tiện ích:** Tự giả mạo chứng chỉ ký Firebase (`X-Android-Cert`), giữ màn hình sáng (`FLAG_KEEP_SCREEN_ON`), tùy chỉnh chu kỳ làm mới Widget & mở ẩn danh, tắt nhắc nhở chuỗi Streak, bỏ qua yêu cầu cập nhật bắt buộc, tùy chọn bỏ qua SSL pinning và gỡ lỗi dung lượng tải lên.

#### Gold, Giao diện & Hiệu năng
- Mở khóa **Locket Gold**, viền avatar Gold và huy hiệu Gold hiển thị cục bộ.
- **Tăng tốc Lịch sử mượt như iOS (`iOS-smooth History & archive boost`):** Lưu cục bộ 5.000 ảnh / 90 ngày, tăng gấp 3 lần cỡ trang History V4, cache hồ sơ bạn bè 7 ngày (cho danh sách trên 100 bạn), tải CDN OkHttp song song 24 luồng, tăng Glide disk cache lên 768 MiB và ngắt nhanh (`<0.1ms`) token App Check để loại bỏ độ trễ 600–900ms.
- **Thư viện FlashList 120Hz**, làm mờ nền kính (`Frosted blur`), tắt rung phản hồi, ẩn lời nhắc nâng cấp / mời bạn bè và tùy chọn đổi tên ứng dụng.

#### Camera & Media
- **Khôi phục nhãn Thời tiết & Vị trí:** Thay thế lời gọi bị Play Integrity / App Check chặn bằng nguồn Thời tiết dự phòng (MET Norway / wttr.in / Open-Meteo) và tìm kiếm địa điểm OpenStreetMap.
- **Chất lượng & Tác vụ nhanh:** Ảnh 1440px+ (92%), video 1080p kéo dài thời lượng, tải video từ thư viện, xem trước thư viện ảnh trên màn hình camera chính, xoay hướng camera, nút tăng sáng chụp đêm 1 chạm, nút bật/tắt micro trực tiếp (tự cấp quyền `RECORD_AUDIO`), giữ nguyên chất lượng video vuông không nén lại.
- **Chú thích & Tiện ích chụp:** Thêm 8 mẫu chú thích trang trí, mở khóa toàn bộ nhãn chú thích 24/7, bỏ giới hạn độ dài chú thích, lưới bố cục camera, zoom bằng phím âm lượng & hẹn giờ, tùy chỉnh mốc chạm zoom, tắt tiếng màn trập, mặc định camera sau, chụp nhanh, chống lật gương camera trước, tối ưu dựng hình camera, chống bấm đúp màn trập, xóa watermark khi chia sẻ và lưu mọi khoảnh khắc.

#### Bảng tin, Lịch sử & Quyền riêng tư
- **Chống thu hồi (`Anti-unsend`):** Lưu giữ bền vững tin nhắn DM và Nhóm khi đối phương thu hồi.
- **Thu hồi & Xóa mở rộng:** Hỗ trợ thu hồi trong Nhóm, bỏ giới hạn 24 giờ và cho phép xóa mục trong Lịch sử.
- **Chế độ ẩn danh (`Ghost Mode`):** Ẩn trạng thái đã xem Locket và đã đọc Chat kèm nút đánh dấu thủ công.
- **Khác:** Hiển thị username trong danh sách bạn bè, ẩn gợi ý kết bạn / tooltip QR & username / banner Rollcall, mốc thời gian chính xác, tùy chỉnh emoji cảm xúc nhanh, sửa lỗi cảm xúc trong Lịch sử, mở khóa Catch Up, mở khóa mã QR 3D & trình quét, nhấn giữ sao chép chú thích, xem & lưu avatar độ phân giải gốc, ẩn cảnh báo chụp/quay màn hình, xuất dữ liệu tài khoản & sao chép liên kết, chặn quảng cáo và tắt toàn bộ tracking/analytics.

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
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:chatgpt:test :extensions:zalo:test :extensions:locket:test
```

Tệp gói `.mpp` được xuất tại `patches/build/libs/patches-*.mpp`.

### Giấy phép & Ghi nhận

Dự án được phát hành theo giấy phép [GNU General Public License v3.0](LICENSE). Xem tệp [NOTICE](NOTICE) để biết chi tiết điều khoản 7c của Morphe và ghi nhận các dự án nguồn mở đóng góp.

---

<a id="en"></a>

## English

**KazeXor Patches** is an open-source multi-app Android patch suite compatible with **Morphe**, currently covering **ChatGPT (`1.2026.335`)**, **Zalo (`26.12.01`)**, and **Locket Widget (`1.247.3` / `1.247.1`)**. All three apps include dedicated in-app settings menus so most privacy, ad-blocking, media, and performance features can be toggled live without re-patching.

### Installation (Morphe Manager)

Click **Add to Morphe** at the top of this page, or add the repository manually in **Morphe Manager → Sources → `+`**:

```text
https://github.com/K4Z3X0R/kazexor-patches
```

| App | Package | Recommended Version | Bundle Format |
| :--- | :--- | :--- | :--- |
| **ChatGPT** | `com.openai.chatgpt` | `1.2026.335` (`2633508`); also supports `1.2026.328` | `arm64-v8a` split `.apks` / `.apkm` |
| **Zalo** | `com.zing.zalo` | `26.12.01` (`261201901`) | `arm64-v8a` split `.apks` / `.apkm` |
| **Locket Widget** | `com.locket.Locket` | `1.247.3` (`636`); also supports `1.247.1` | Universal `.apkm` |

### ChatGPT (40 Patches · [Docs & Verification Reports](docs/chatgpt/PATCH_CATALOG.md))

#### Settings Hub & Power Tools (`ChatGPT X0R`)
- **Bilingual Settings (`ChatGPT X0R`):** Injected directly inside ChatGPT Settings plus a launcher shortcut (`zaxor-chatgpt://settings`), featuring live Vietnamese / English / Auto switching, diacritic-insensitive search, **Master Pause** (preserving saved toggle states), JSON backup/restore, and local diagnostic logs.
- **Productivity:** **4-Format Chat Export** (`.md`, CSP-hardened `.html`, `.json`, `.txt`), **Bulk Backup**, **Offline Local SQLite Search**, **Fenced Code Block Extractor**, **Local Chat Analytics**, **Prompt Library** (10 built-in VI/EN templates + custom CRUD), **Plain-Text Copy**, **Clean Tracking URLs** (`Clipboard` + `CustomTabsIntent.launchUrl`), **External Browser**, **Voice Media Speaker Routing**, and **Developer Settings + Live Statsig Feature Flag Explorer**.

#### Declutter, AMOLED Studio & Ergonomics
- **Declutter:** Hide ads, upgrade prompts, follow-up suggestions, UI clutter/tooltips, home starter prompts, sidebar extra sections, chat/legal disclaimers, and R8-resilient Google Play Core update & review prompts.
- **Display & Comfort:** **AMOLED Dark Theme Studio** (Pure Black `#000000`, Midnight Navy `#050914`, Obsidian `#0A0A0D` for Jetpack Compose & Window while preserving Light mode), **Force 120Hz+ refresh rate**, **Immersive fullscreen mode**, **In-app font scale (80–140%)**, **Screen orientation control**, **Keep screen awake**, **Double-tap Back to exit**, **Disable haptics + 15-API SafeVibrator**, plus opt-in **Custom UI & Monospace fonts** and **Custom app name**.

#### Privacy, Security & System (100% Non-Root)
- **Privacy & Hardening:** Telemetry & tracker blocking (Sentry, Datadog, Segment, Bitdrift, Valdi Analytics, `AD_ID`), **Temporary chats by default**, **Screen capture protection (`FLAG_SECURE`)** across Activity & dialogs, fail-closed **Biometric / PIN App Lock** (`KeyguardManager`), **Spoof region/locale/timezone**, plus opt-in **Bypass SSL pinning** (User CA + OkHttp `CertificatePinner`, keeping TLS hostname verification intact), **Strip Mic/Camera** & **Location/Contacts/Phone permissions**, **Lower `minSdkVersion` (Android 10/11)**, **Clone package**, **GmsCore / MicroG-RE support**, **Spoof app signature** (`signatures` + Android 9+ `SigningInfo`), and **Spoof install source**.

### Locket Widget (57 Patches)

#### Settings & Diagnostics
- **Bilingual Settings (`Cài đặt Zaxor Locket`):** Locket-styled bottom sheet with live Vietnamese / English / Auto switching, diacritic-insensitive search, master Pause switch, **Firebase Remote Config Explorer**, public profile lookup (`locket.cam`), and diagnostic log export.
- **Network & Utilities:** Self-contained Firebase signing certificate spoofing (`X-Android-Cert`), keep screen awake (`FLAG_KEEP_SCREEN_ON`), widget refresh interval & stealth open, streak/nudge silencer, bypass forced updates, opt-in SSL pinning bypass, and opt-in upload size debug.

#### Gold, UI & Performance
- Unlock **Locket Gold**, Gold avatar ring, and local Gold badge.
- **iOS-smooth History & archive boost:** 5,000-photo 90-day local archive, 3× larger History V4 pagination, 7-day friend profile cache (100+ friends), 24× parallel OkHttp CDN downloads, 768 MiB Glide disk cache, and `<0.1ms` App Check token fast-fail eliminating 600–900ms stalls.
- **120Hz FlashList fast gallery**, frosted background blur, disable haptics, hide upgrade & invite prompts, and opt-in custom launcher app name.

#### Camera & Media
- **Fix Weather & Location overlays:** Restores live Weather (MET Norway / wttr.in / Open-Meteo failover) and OpenStreetMap Location search broken by Play Integrity / App Check on re-signed APKs.
- **Quality & Capture:** 1440px+ 92% photos, 1080p extended video, upload videos from camera roll, camera roll home preview, camera orientation rotation, 1-tap night brightness boost, live microphone toggle (with auto `RECORD_AUDIO` permission), and lossless square video passthrough.
- **Captions & Controls:** 8 decorative caption presets, unlock all caption overlays 24/7, unlimited captions, camera grid overlay, volume zoom & self-timer, custom zoom tap stops, silent shutter, default back camera, faster shutter, unmirror front camera, smooth camera render, double-shutter guard, remove share watermarks, and save/share any moment.

#### Feed, History & Privacy
- **Anti-unsend:** Persistently retains retracted DM and Group Chat messages.
- **Extended unsend & delete:** Group Chat unsend, no 24-hour limit, and History deletion.
- **Ghost Mode:** Anonymous Locket views and chat reading with manual mark-viewed/read buttons.
- **Additional tools:** Show usernames in friend lists, hide friend suggestions / QR & username tooltips / Rollcall banners, exact timestamps, custom quick reactions, fix History reactions, unlock Catch Up, unlock 3D QR profile & scanner, long-press copy captions, full-res avatar viewer & save, screenshot/recording privacy, account export & copy link, ad removal, and full telemetry/analytics disabling.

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
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:chatgpt:test :extensions:zalo:test :extensions:locket:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

### License & Attributions

Licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for Morphe section 7c compliance and full third-party attributions.
