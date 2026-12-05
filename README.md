# KazeXor Patches

> **[🇻🇳 Tiếng Việt](#-tiếng-việt)** · **[🇬🇧 English](#-english)** · **[📦 Danh sách đầy đủ 114 bản vá (`PATCHES.md`)](PATCHES.md)**

Bộ bản vá cộng đồng đa ứng dụng dành cho Android tương thích với **Morphe** — nổi bật với **Zalo (`com.zing.zalo` `26.12.01` ARM64 — 57 bản vá)** và **Locket Widget (`com.locket.Locket` `1.247.3` / `1.247.1` — 57 bản vá)**.

<p>
  <a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
    <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
  </a>
</p>

## Ứng Dụng & Bản Vá Hỗ Trợ / Supported Apps & Patches

<!-- PATCHES_START -->
> **[v1.0.2](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.0.2)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**114 patches** across **2 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 57 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 2 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 57 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
<!-- PATCHES_END -->

---

## 🇻🇳 Tiếng Việt

**KazeXor Patches** là kho bản vá đa ứng dụng (`multi-app`) mã nguồn mở dành cho **Morphe**. Cả **Zalo** và **Locket Widget** đều được tích hợp sẵn **menu Cài đặt trực tiếp bên trong ứng dụng** — hầu hết tính năng bảo mật, chặn quảng cáo, tải media, mở khóa Gold và nâng cấp hiệu năng đều hoạt động ngay sau khi vá và có thể bật/tắt trực tiếp mà không cần vá lại APK.

### Cài Đặt Nhanh (Morphe Manager)

1. Bấm nút **Add to Morphe** ở đầu trang, **hoặc** mở **Morphe Manager → Sources (Nguồn bản vá) → `+`** và dán đường dẫn repo:
   ```text
   https://github.com/K4Z3X0R/kazexor-patches
   ```
2. Tải đúng file APK/APKM gốc từ Google Play / APKMirror rồi tiến hành vá trong Morphe Manager.

> **Phiên bản APK gốc khuyến nghị:**
> - **Zalo:** Bản chính thức Google Play / APKMirror `com.zing.zalo` **`26.12.01`** (`261201901`, gói tách `arm64-v8a` `.apks`/`.apkm`).
> - **Locket Widget:** Bản chính thức Google Play / APKMirror `com.locket.Locket` **`1.247.3`** (`636`, gói phổ quát `.apkm`, hỗ trợ thêm `1.247.1`).

### Tính Năng Nổi Bật — Locket Widget (57 Bản Vá)

- **Cài đặt song ngữ trực tiếp (`Cài đặt Zaxor Locket` — Tiếng Việt / English / Tự động):** Giao diện bottom sheet đồng bộ phong cách Locket, chuyển ngôn ngữ tức thì không cần khởi động lại, tìm kiếm song ngữ không dấu, công tắc tạm dừng tổng (`Master Pause`), **Trình khám phá Firebase Remote Config**, **Tra cứu trang cá nhân / người nổi tiếng (`locket.cam`)**, và xuất nhật ký chẩn đoán.
- **Mở khóa Gold, Giao diện & Hiệu năng:** Mở khóa **Locket Gold**, viền avatar Gold & huy hiệu Gold hiển thị riêng tư, **Thư viện FlashList tốc độ cao** (tái sử dụng lưới Lịch sử 120Hz siêu mượt), làm mờ nền kính (`Frosted blur`), tắt rung phản hồi (`Haptics`), ẩn banner nâng cấp & mời bạn bè, tùy chọn đổi **Tên ứng dụng tùy chỉnh**.
- **Camera & Media:**
  - **Sửa lỗi nhãn Thời tiết & Vị trí (`Fix Weather & Location overlays`):** Khôi phục nhãn Thời tiết thời gian thực (tự động chuyển dự phòng MET Norway / wttr.in / Open-Meteo) và tìm kiếm Địa điểm OSM vốn bị Play Integrity / Firebase App Check chặn trên bản APK ký lại.
  - **Chất lượng ảnh/video cao:** Ảnh 1440px+ chất lượng 92%, video 1080p kéo dài thời lượng, tải video trực tiếp từ thư viện máy, **Xem trước thư viện ảnh ngay trên màn hình camera chính**, **Xoay hướng camera**, **Tăng sáng màn hình chụp đêm** (nút mặt trời 1 chạm trong ngăn kéo camera).
  - **Nút bật/tắt micro trực tiếp** (trong ngăn kéo camera + tự cấp quyền `RECORD_AUDIO`), **8 mẫu chú thích trang trí có sẵn** + **Mở khóa toàn bộ nhãn chú thích 24/7**, chú thích không giới hạn độ dài.
  - Lưới bố cục camera, zoom bằng phím âm lượng & hẹn giờ chụp, tùy chỉnh các mốc chạm zoom, tắt tiếng màn trập, mặc định camera sau, chụp nhanh hơn, chống lật gương camera trước, giữ nguyên chất lượng video vuông không nén lại, tối ưu dựng hình camera, chống bấm đúp màn trập, xóa watermark khi chia sẻ, lưu & chia sẻ mọi khoảnh khắc.
- **Bảng tin, Lịch sử & Quyền riêng tư:**
  - **Tăng tốc Lịch sử & Kho lưu trữ mượt như iOS (`iOS-smooth History & archive boost`):** Mở rộng kho lưu trữ cục bộ 5.000 ảnh / 90 ngày, tăng gấp 3 lần cỡ trang History V4, cache hồ sơ bạn bè 7 ngày cho danh sách 100+ bạn, tải CDN OkHttp song song 24 luồng, tăng bộ nhớ đệm đĩa Glide lên 768 MiB và ngắt nhanh (`fast-fail <0.1ms`) các vòng lặp Play Integrity / App Check tránh khựng 600–900ms.
  - **Chống thu hồi tin nhắn (`Anti-unsend`):** Lưu bền vững tin nhắn DM/Nhóm bị đối phương thu hồi.
  - **Thu hồi & Xóa mở rộng:** Thu hồi tin nhắn trong Nhóm, bỏ giới hạn 24 giờ và cho phép xóa mục trong Lịch sử.
  - **Chế độ ẩn danh (`Ghost Mode`)** cho Locket & Chat (kèm nút con mắt tự đánh dấu đã xem/đã đọc thủ công), **Hiển thị username trong danh sách bạn bè**, **Ẩn gợi ý kết bạn & tooltip QR/username phiền phức**, **Ẩn banner Rollcall**.
  - Hiển thị mốc thời gian chính xác, tùy chỉnh emoji cảm xúc nhanh, sửa lỗi thả cảm xúc trong Lịch sử, mở khóa thẻ Catch Up, mở khóa mã QR hồ sơ 3D & trình quét, nhấn giữ sao chép chú thích, xem & lưu avatar độ phân giải gốc, ẩn thông báo chụp/quay màn hình, xuất dữ liệu tài khoản & sao chép liên kết, chặn quảng cáo và tắt toàn bộ tracking/analytics.
- **Mạng, Widget & Chẩn đoán:** Tự giả mạo chứng chỉ ký Firebase (`X-Android-Cert`), **Giữ màn hình luôn sáng** (`FLAG_KEEP_SCREEN_ON`), tùy chỉnh chu kỳ làm mới Widget & mở ẩn danh, tắt thông báo chuỗi Streak/nhắc nhở, bỏ qua ép cập nhật, tùy chọn **Bỏ qua SSL pinning**, và tùy chọn **Gỡ lỗi dung lượng tải lên**.

### Tính Năng Nổi Bật — Zalo (57 Bản Vá)

#### Quyền riêng tư & Chống thu hồi
- **Giữ tin nhắn đã thu hồi** *(bật sẵn mặc định)* — giữ lại tin nhắn và hình ảnh bị thu hồi kèm **nhãn đỏ nổi bật (`Đã thu hồi` / `Recalled`)** ngay trong bong bóng chat và chân ảnh/video.
- **Khóa cuộc trò chuyện chỉ đọc (`Read-only chats`)** *(bật/tắt trực tiếp)* — nhấn giữ bất kỳ đoạn chat nào để khóa chỉ đọc, chống lỡ tay gửi tin nhắn, thả cảm xúc, bắn tim nhanh hay bấm gọi nhầm.
- **Ẩn trạng thái xem Nhật ký / Khoảnh khắc (`Hide story views`)** *(bật sẵn)* — xem Story ẩn danh hoàn toàn, chặn gói socket báo đã xem (`1343`/`1356`).
- **Ẩn đang soạn tin (`Hide text typing`)** — hook thống nhất `SendTypingUseCase` cho cả chat 1-1 và nhóm trên `26.12.01`.
- **Ẩn trạng thái Đã xem (`Read receipts`)** kèm nút **Đánh dấu đã đọc** ngay trên thanh công cụ chat và ngay từ thanh thông báo.
- **Ẩn trạng thái Đã nhận (`Delivery receipts`)** & **Xem trạng thái trực tuyến ẩn danh**.
- **Vượt bảo vệ cuộc trò chuyện (`Bypass conversation protection`)** — mở khóa chụp màn hình, quay màn hình, sao chép, chuyển tiếp và lưu media trong các đoạn chat bị hạn chế.
- **Tắt đo đạc từ xa & Ad ID (`Disable telemetry`)** — gỡ quyền `AD_ID`, chặn Crashlytics, bật giới hạn theo dõi Adtima LAT và loại bỏ mạng quảng cáo AdMob/DFP/IMA.

#### Chặn quảng cáo & Giao diện tinh gọn
- **Chặn toàn diện quảng cáo:** Ẩn quảng cáo Nhật ký, quảng cáo trong Tin nhắn, quảng cáo Zalo Video, bài tài trợ & quảng cáo ngoại tuyến *(Stories, Cộng đồng, Adtima offline — bật sẵn mặc định)*.
- **Ẩn zStyle & zBusiness** *(bật/tắt được)* — ẩn hộp thoại zStyle và dọn banner quảng cáo zBusiness/zStyle trong mục Cá nhân.
- **Lọc thông báo khuyến mãi** & tùy chọn **Bật thông báo người lạ**.
- **Ẩn tài khoản OA trong Tin nhắn** (ẩn + tự tắt tiếng Official Accounts), **Ẩn Hộp Media**, **Ẩn Hộp Kinh doanh**, **Tắt tiếng thông báo `@All`**.
- **Tùy biến thanh điều hướng** (ẩn tab Khám phá / Danh bạ / Nhật ký & sắp xếp lại thứ tự), **Lưới danh bạ gần đây trong Tìm kiếm** *(lưới 5×2 cho 10 liên hệ gần nhất)*, **Thanh điều hướng kính lỏng (`Liquid glass`)** và **Menu cuộc trò chuyện dạng kính**.
- **Viền sao chổi avatar chat** *(hiệu ứng viền động 5 màu tùy chỉnh)*, **Chủ đề tối AMOLED đen tuyền**, **Đổi màu nhấn (`Accent color`)**, **Đổi biểu tượng ứng dụng**, **Phông chữ tùy chỉnh**, **Âm thanh tùy chỉnh**.

#### Media, Sao lưu, Nhắn tin & Cuộc gọi
- **Lưu mọi định dạng Media:** Tải ảnh đại diện/ảnh bìa, Story, Zalo Video (MP4 + ghép luồng HLS), video Nhật ký và ảnh bài viết (tự động chuyển đổi JPEG XL → JPEG tương thích mọi máy).
- **Ép chất lượng video gửi đi cao nhất** *(bật/tắt được)* — nâng chuẩn nén video gửi đi lên 1080p, 8 Mbps, 60 fps (`high` profile).
- **Gửi ảnh chất lượng gốc** & **Giữ quyền truy cập media hết hạn**.
- **Bộ sao lưu Google Drive hoàn chỉnh:** **Sao lưu Drive qua microG** *(mở khóa luôn sao lưu ảnh lên Google Drive)*, **Gỡ giới hạn tuổi sao lưu media**, **Bỏ qua quyền Danh bạ khi dùng Drive**, và **Tùy chỉnh chu kỳ tự động sao lưu** *(1h / 3h / 6h / 12h / 24h)*.
- **Ghi âm & Ghi hình cuộc gọi:** Hỗ trợ cả cuộc gọi 1-1 (âm thanh + video gốc) và gọi nhóm (Java WebRTC âm thanh + video) kèm tùy chọn tự ghi & tự gửi.
- **Ẩn thông báo kết thúc cuộc gọi** & tùy chọn **Sửa âm lượng gọi video**.
- **Định dạng văn bản phong phú** (thanh công cụ `Aa`), **Bộ chọn cảm xúc chat**, **Tin nhắn nhanh không giới hạn** (lưu DB cục bộ), **Tùy chỉnh số dòng khung nhập tin**, **Bong bóng chat (`Chat heads`) thay cho Android Bubbles**, **Mở liên kết bằng trình duyệt ngoài**.
- **Sao lưu & Khôi phục Cài đặt an toàn (`Settings Backup`):** Xuất/nhập cấu hình JSON tiện lợi qua SAF, tự động lọc bỏ toàn bộ key riêng tư gắn ID tài khoản/đoạn chat và bảo vệ vòng đời Android Fragment.
- Tùy chọn **Kho lưu tệp chat (`ZVault`)**, **Thời gian ân hạn khóa mật khẩu**, **Nhân bản gói (`Clone package`)**, và **Đổi ứng dụng chọn ảnh (`Photos picker`)**.
- **Sửa chữ ký thư viện native** (`arm64-v8a` `libnative_utils.so`) & **Nhật ký lỗi (`Bug log`)** *(truy vết patch gây crash, chia sẻ log 1 chạm, và cổng gửi phản hồi 1 chạm tùy chọn qua [`feedback-worker/`](feedback-worker/DEPLOY.md) với 5 lớp chống spam → GitHub Issues + Telegram)*.

### Tự Biên Dịch Tại Máy (`Building Locally`)

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test
```

Gói `.mpp` sau khi biên dịch nằm tại `patches/build/libs/patches-*.mpp`.

### Giấy Phép & Ghi Nhận Nguồn Mở

**KazeXor Patches** được phát hành theo giấy phép [GNU General Public License v3.0](LICENSE). Xem tệp [NOTICE](NOTICE) để biết đầy đủ thông tin tuân thủ điều khoản 7c của Morphe và danh sách các dự án cộng đồng đóng góp.

---

## 🇬🇧 English

**KazeXor Patches** is an open-source multi-app patch suite for Android compatible with **Morphe** — featuring **Zalo (`com.zing.zalo` `26.12.01` ARM64 — 57 patches)** and **Locket Widget (`com.locket.Locket` `1.247.3` / `1.247.1` — 57 patches)**.

Both apps ship with integrated in-app settings menus — most privacy, ad-blocking, media-saving, Gold/feature unlocks, and performance upgrades work immediately out of the box and can be toggled live without re-patching.

### Quick Install (Morphe Manager)

Click the **Add to Morphe** button at the top of this page, or manually add this repository URL in **Morphe Manager → Sources → `+`**:

```text
https://github.com/K4Z3X0R/kazexor-patches
```

> **Target APKs:**
> - **Zalo:** Official Google Play / APKMirror `com.zing.zalo` **`26.12.01`** (`261201901`, `arm64-v8a` split `.apks`/`.apkm`).
> - **Locket Widget:** Official Google Play / APKMirror `com.locket.Locket` **`1.247.3`** (`636`, universal `.apkm`; also supports `1.247.1`).

### Highlights — Locket Widget (57 Patches)

- **Bilingual Settings (`Cài đặt Zaxor Locket` — Vietnamese / English / Auto)** — Locket-styled bottom sheet with instant live language switching, diacritic-insensitive bilingual search, master Pause switch, **Firebase Remote Config Explorer**, **Public Profile / Celebrity Lookup (`locket.cam`)**, and diagnostic log export.
- **Gold, UI & Performance** — Unlock Gold, Gold avatar ring & self-only Gold badge, **FlashList fast gallery** (120Hz History grid recycler), Frosted background blur, Disable haptic feedback, Hide upgrade & invite prompts, opt-in **Custom app name**.
- **Camera & Media** — **Fix Weather & Location overlays** (restores live Weather via MET Norway / wttr.in / Open-Meteo failover & OSM Location search broken by Play Integrity / App Check on re-signed APKs), High-quality media (1440px+ 92% photos, 1080p extended video), Upload videos from camera roll, **Camera roll home preview**, **Camera orientation rotation**, **Camera brightness boost** (1-tap night selfie fill-light sun icon in viewfinder drawer), **Microphone toggle** (live viewfinder drawer button + auto `RECORD_AUDIO` permission), **Extra caption presets** (8 decorative gradient/emoji cards) + **Unlock all caption overlays 24/7**, Unlimited captions, Camera grid overlay, Volume zoom & self-timer, Extended zoom tap stops, Force-silent shutter, Default back camera, Faster camera shutter, Unmirror front camera, Lossless square video passthrough, Smooth camera UI render, Prevent double shutter firing, Remove share watermarks, Save & share any moment.
- **Feed, History & Privacy** — **iOS-smooth History & archive boost** (5,000-photo 90-day local archive, 3× larger History V4 pagination, 7-day friend profile cache for 100+ friends, 24× parallel OkHttp CDN downloads, 768 MiB Glide disk cache & `<0.1ms` App Check token fast-fail eliminating 600–900ms stalls), **Anti-unsend** (persistent retracted DM/Group message keeper), Unsend & delete (Group Chat unsend + no 24h limit + History delete), Ghost mode for Lockets & Chat (with manual mark-viewed/read icons), **Show usernames in friend lists**, **Hide History friend suggestions & nagging QR/username tooltips**, **Hide Rollcall banners**, Exact timestamps, Custom quick reactions, Fix reactions in History, Unlock Catch Up deck, Unlock 3D QR profile & scanner, Long-press copy captions, Full-res avatar viewer & save, Screenshot & recording privacy, Account export & copy link, Remove ads, Disable tracking & analytics.
- **Network, Widgets & Diagnostics** — Self-contained **Spoof Firebase signing certificate** (`X-Android-Cert`), **Keep screen awake** (live `FLAG_KEEP_SCREEN_ON`), Widget refresh control (custom interval & stealth open), Streak & nudge silencer, Bypass forced updates, opt-in **Bypass SSL pinning**, and opt-in **Upload size debug**.

### Highlights — Zalo (57 Patches)

#### Privacy & Anti-Recall
- **Keep recalled messages** *(enabled out of the box)* — keeps incoming recalled messages and photos with a **vivid crimson pill badge** (`Đã thu hồi` / `Recalled`) in both chat bubbles and media footers.
- **Read-only chats** *(new, toggleable)* — long-press any conversation to lock it read-only, preventing accidental messages, emoji reactions, quick-hearts, or calls.
- **Hide story views** *(enabled out of the box)* — watch Stories anonymously without sending socket view packets (`1343`/`1356`).
- **Hide text typing** — unified `26.12.01` `SendTypingUseCase` hook covering both 1-1 and group chats.
- **Hide read receipts** + in-chat **Mark as read** toolbar button + **Mark as read from notifications**.
- **Hide delivery receipts** & **View online status privately**.
- **Bypass conversation protection** — unblocks screenshots, screen recording, copying, forwarding, and media saving in protected chats.
- **Disable telemetry & Ad ID** — strips `AD_ID` permissions, silences Firebase Crashlytics sinks, forces Adtima LAT, and removes AdMob/DFP/IMA ad networks.

#### Ad-Free & Clean Interface
- **Hide feed ads**, **Hide ads in Messages**, **Hide Zalo Video ads**, and **Disable sponsored and offline ads** *(Stories, Community, Adtima offline ads — all enabled out of the box)*.
- **Hide zStyle and zBusiness** *(toggleable)* — hides the zStyle conversation and removes zBusiness/zStyle promos in the Personal tab.
- **Filter promo notifications** *(toggleable)* & **Enable stranger notifications** *(opt-in toggle)*.
- **Hide OA accounts in Messages** (hide + auto-mute Official Accounts), **Hide Media Box**, **Hide Business Box**, **Mute @All notifications**.
- **Customize navigation tabs** (hide Discovery/Contacts/Timeline & reorder tabs), **Search recent contacts grid** *(5×2 grid for 10 recent contacts)*, **Liquid glass navigation bar**, and **Conversation glass menu**.
- **Chat avatar comet** *(customizable 5-color animated comet border)*, **AMOLED dark theme**, **Custom accent color**, **Custom app icon**, **Custom font**, **Custom sounds**.

#### Media, Backup, Chat & Calls
- **Save media** — download profile avatars/covers, Stories, Zalo Videos (MP4 + HLS remux), feed videos, and post photos (with automatic JPEG XL → JPEG conversion).
- **Force highest video quality** *(toggleable)* — upgrades outgoing video compression to 1080p, 8 Mbps, 60 fps (`high` profile).
- **Send photos in original quality** & **Keep expired media accessible**.
- **Complete Google Drive Backup Suite**: **Drive backup via microG** *(includes Google Drive photo backup unlock)*, **Remove media backup age limit**, **Bypass Drive Contacts permission**, and **Configurable backup interval** *(1h / 3h / 6h / 12h / 24h)*.
- **Call recording** — 1-1 (native audio + video) and group calls (Java WebRTC audio + video) with optional auto-record & auto-send.
- **Hide call ended toast** *(toggleable)* & optional **Fix video call volume**.
- **Rich text formatting** (`Aa` composer toolbar), **Chat reaction picker**, **Unlimited quick messages** (local DB storage), **Message input lines**, **Chat heads instead of Android bubbles**, **Open links in external browser**.
- **Hardened Settings Backup** — SAF JSON export/import that strips all colon-scoped per-account/per-chat keys and protects Fragment lifecycle state.
- Optional **Chat File Keeper (ZVault)**, **Passcode relock grace**, **Clone package**, and **Change Photos picker package**.
- **Native signature fix** (`arm64-v8a` `libnative_utils.so`) & **Bug log** *(crash attribution, 1-tap share log, and opt-in 1-tap feedback gateway via [`feedback-worker/`](feedback-worker/DEPLOY.md) with 5-layer anti-spam → GitHub Issues + Telegram)*.

### Building Locally

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test :extensions:locket:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

### License & Attributions

KazeXor Patches is licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for full Morphe 7c compliance and third-party attributions.
