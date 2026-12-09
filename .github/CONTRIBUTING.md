# Contributing to KazeXor Patches / Đóng góp vào KazeXor Patches

[Tiếng Việt](#vi) · [English](#en) · [Security Policy](SECURITY.md) · [Code of Conduct](CODE_OF_CONDUCT.md) · [Patch Catalog](../PATCHES.md)

---

<a id="vi"></a>

## Tiếng Việt

Cảm ơn bạn đã đóng góp cho **KazeXor Patches** — hệ sinh thái bản vá Android **100% Non-Root** mã nguồn mở cho **Morphe** (hiện hỗ trợ **48 ứng dụng / 2.300+ bản vá** tích hợp **Aurora X0R v4.0 Adaptive UI**, **96 ngôn ngữ / 9 ngôn ngữ RTL**, và **Trung tâm Hỗ trợ & Chẩn đoán Thông minh**).

Để bảo vệ chất lượng ở chuẩn kỹ sư trưởng (`Principal Engineering Bar`), mọi Pull Request phải tuân thủ kiến trúc mô-đun, chính sách an toàn/bản quyền và vượt qua toàn bộ quy trình kiểm định tự động dưới đây.

### 1. Kiến trúc kho mã nguồn

| Thư mục | Vai trò & Công nghệ |
| :--- | :--- |
| `patches/` | Định nghĩa bản vá **Kotlin** (`Morphe Patcher 2.7`, JVM 11/21), Fingerprint cấu trúc, biến đổi DEX/Smali & tài nguyên. |
| `extensions/` | Thư viện runtime **Java** biên dịch bằng R8, nhắm mục tiêu **Android API 26+** (`AnimalSniffer` kiểm tra cứng, 0 vi phạm). |
| `shared-ui/` | Hệ thiết kế **Aurora X0R v4.0** (Bento Hub, AGSL `0.25×`, `AuroraPerformanceGovernor`, mã chia sẻ chủ đề `X0R1-` CRC32, **96 ngôn ngữ / 9 RTL**, Support Center & `AuroraRedactor`). |
| `scripts/` | **9 cửa ải kiểm định tự động** (Chất lượng danh mục & quét bí mật, Feature Gap, 96 ngôn ngữ, Support Center, Kiểm toán D8 `RETURN_VOID`, Discord HBC98, Điều phối thiết bị FIFO, Xử lý chẩn đoán & Crash). |
| `docs/registries/` | Sổ cái máy đọc (`JSON`) theo dõi phiên bản APK, nguồn gốc upstream, kiểm thử thiết bị thật & khả năng tương thích Android 7–18. |

### 2. Quy trình làm việc chuẩn (Git & Branching)

1. **Fork** kho mã nguồn và tạo nhánh chủ đề sạch từ `main` (hoặc `dev`):
   - `feat/<app>-<ten-tinh-nang>` — tính năng / bản vá mới
   - `fix/<app>-<so-issue>` — sửa lỗi / hồi quy
   - `perf/<app>-<mo-ta>` — tối ưu hiệu năng / bộ nhớ / khung hình
   - `docs/<mo-ta>` hoặc `chore/<mo-ta>` — tài liệu / bảo trì CI
2. **Giữ commit nguyên tử** theo chuẩn **Conventional Commits** (vì hệ thống phát hành tự động `semantic-release` sinh bản phát hành & Attestation trực tiếp từ tiêu đề commit):
   - `feat(instagram): ...`, `fix(zalo): ...`, `perf(capcut): ...`, `docs(...): ...`, `chore(...): ...`
   - Khuyến khích ký commit bằng **SSH hoặc GPG** (`git commit -S`).
3. **Không bao giờ** đẩy tệp APK/APKM/XAPK gốc hoặc bản vá, khóa ký (`.keystore`/`.jks`), tệp `.env`, token, hoặc thư mục `build/` lên Git.

### 3. Tiêu chuẩn kỹ thuật & bảo mật bất biến (Bắt buộc 100%)

- **100% Non-Root Production:** Mọi bản vá ổn định phải chạy mượt trên máy Android phổ thông chưa root. **Cấm tuyệt đối** phụ thuộc `su`, Magisk, KernelSU, LSPosed/Xposed, `Runtime.exec`, `ProcessBuilder("su")`, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, `MANAGE_EXTERNAL_STORAGE`.
- **Tôn trọng bản quyền, thanh toán & công bằng (`Zero Prohibited Bypasses`):** Không mở khóa trái phép gói trả phí (VIP/Pro/Nitro/Diamond/Premium/Super/WARP+), không phá Widevine DRM / Play Billing / Play Integrity, không xóa watermark/anti-tamper bản quyền (như `libluster.so` / `CrackingInterceptor` ở CapCut), bảo vệ quyền riêng tư View-Once, và khóa cứng `fail-closed` chống gian lận trong ván đấu trực tiếp ở Chess.com.
- **Không hardcode tên lớp/tài nguyên bị làm rối (`Zero Hardcoded Obfuscation`):** Cấm tuyệt đối `LX/...`, `Lp/...`, hay mã hex tài nguyên `0x7f......`. Luôn dùng Fingerprint cấu trúc và tra cứu tài nguyên động theo tên.
- **An toàn Bytecode D8/R8 & ART (`Zero VerifyError`):**
  - Mọi hook chèn trước `RETURN_VOID` có dùng thanh ghi tham số `p0..pN` **bắt buộc** dùng `ReturnVoidSafety.kt` (`insertSafeReturnVoidHook` / `isParamRegisterClobbered`) hoặc `ReturnHookSafety.kt` (`isParamIntact`) hoặc bắt tham số tại đầu hàm (`index 0`) qua `ThreadLocal<Deque<WeakReference<...>>>`.
  - Ưu tiên `invoke-static/range { pN .. pN }` cho thanh ghi tham số để tránh tràn 4-bit (`>= 16`).
  - Các lời gọi Android API 28–35+ (như `getCurrentThermalStatus`, `getDisplay`, `EXTRA_IS_SENSITIVE`, `clearPrimaryClip`) **bắt buộc** tách vào lớp tĩnh lồng nhau `Api28`/`Api29`/`Api30`/`Api31`/`Api33` sau kiểm tra `Build.VERSION.SDK_INT` để `AnimalSniffer API 26` sạch 100%.
  - Mã JS nhúng cho Discord (`bootstrap.js`) **bắt buộc** là **ES5 thuần 7-bit ASCII** tương thích Hermes `HBC98`.
- **Không làm nửa vời & Đảo ngược được khi tắt (`Zero Fake Switches`):**
  - Mọi công tắc trong Cài đặt phải nối trực tiếp tới logic thực thi thật; khi tắt (`OFF`) phải khôi phục trạng thái gốc (màu sắc, nền, độ mờ, tần số quét, DOM).
  - Cấm xóa tệp/cache đồng bộ trên Main UI Thread (luôn đẩy sang luồng nền có cờ chặn trùng `AtomicBoolean`), tránh vòng giữ mạnh `Activity` trong `WeakHashMap` (bọc bằng `WeakReference`).
- **Tương thích giấy phép GPL-3.0 §7(b)/(c)/(e):** Mọi mã nguồn tham khảo hoặc kế thừa từ dự án mã nguồn mở hợp lệ (`GPL-3.0`, `MIT`, `Apache-2.0`, `BSD`) phải ghi rõ nguồn, giấy phép và commit SHA trong [`NOTICE`](../NOTICE). Cấm sao chép mã từ kho không có giấy phép (`NOASSERTION` / `NONE`) — bắt buộc tự cài đặt độc lập (`clean-room`).

### 4. Bộ kiểm định bắt buộc trước khi mở Pull Request

Chạy toàn bộ 3 tầng kiểm định sau trên máy cục bộ trước khi gửi PR:

#### Tầng 1 — Biên dịch Gradle, Unit Test, AnimalSniffer API 26 & Sinh danh mục
```bash
./gradlew test :patches:buildAndroid :patches:checkAndroidApi :patches:generatePatchesList --no-daemon
```

#### Tầng 2 — Toàn bộ 9 cửa ải kiểm định tự động (Khớp 100% với GitHub Actions CI)
```bash
python3 scripts/portfolio_quality_gate.py --root . --strict-warnings
python3 scripts/feature_gap_gate.py --root . --strict
python3 scripts/localization_quality_gate.py --root . --strict
python3 scripts/support_center_gate.py --root . --strict
python3 scripts/verify_return_hooks_audit.py --root . --strict
node scripts/test_discord_bootstrap.mjs
python3 scripts/test_device_coordinator.py
python3 scripts/test_crash_triage_engine.py
python3 scripts/test_diagnostic_processor.py
```

#### Tầng 3 — Xác minh APK thật & Thiết bị thực tế (khi thay đổi hook bytecode / UI)
1. Vá APK gốc hợp lệ bằng **Morphe CLI** với cờ `--validate` (**tuyệt đối không dùng `--force`**) và kiểm tra chữ ký bằng `apksigner verify`.
2. Kiểm thử cài đặt, xác minh ART (`scripts/art_verify_gate.py` — `dex2oat64`/`dex2oat32` báo **`0` lỗi `VerifyError`**), bật/tắt sống công tắc (`ON/OFF`), và kiểm tra Logcat `0` fatal crash trên thiết bị Android thật hoặc máy ảo **Non-Root thuần (`su = NO_SU`)**.
3. Khi dùng chung thiết bị kiểm thử giữa nhiều phiên, luôn giữ khóa hàng đợi FIFO độc quyền qua `scripts/device_coordinator.py`.

### 5. Tạo Pull Request
Điền đầy đủ mẫu [`.github/PULL_REQUEST_TEMPLATE.md`](PULL_REQUEST_TEMPLATE.md), nêu rõ **ứng dụng mục tiêu, phiên bản APK, nguyên nhân gốc / thiết kế, kết quả chạy 9 cửa ải và bằng chứng thiết bị thực tế**.

---

<a id="en"></a>

## English

Thank you for contributing to **KazeXor Patches** — an open-source, **100% Non-Root** Android patch suite for **Morphe** (**48 apps · 2,300+ patches**, featuring the **Aurora X0R v4.0 Adaptive Design System**, **96 global languages / 9 RTL locales**, and an in-app **Smart Support & Diagnostics Center**).

### 1. Repository Architecture

| Directory | Responsibility & Stack |
| :--- | :--- |
| `patches/` | **Kotlin** Morphe Patcher 2.7 definitions, structural fingerprints, DEX/Smali & resource transformations. |
| `extensions/` | **Java** runtime extensions (R8-minified, strictly **Android API 26+** verified by `AnimalSniffer`). |
| `shared-ui/` | **Aurora X0R v4.0** adaptive hub (Bento UI, `0.25×` AGSL shader, `AuroraPerformanceGovernor`, CRC32 `X0R1-` theme share codes, **96 locales / 9 RTL**, Support Center & `AuroraRedactor`). |
| `scripts/` | **9 automated quality & safety gates** (portfolio/secret scanner, feature-gap ledger, 96-locale l10n, support center, D8 `RETURN_VOID` clobber auditor, Discord HBC98 tests, FIFO device coordinator, crash & diagnostic engines). |
| `docs/registries/` | Machine-readable JSON accountability ledgers for APK versions, upstream provenance, real-device tests, and Android 7–18 compatibility. |

### 2. Git & Branching Workflow

1. **Fork** the repository and create a topic branch from `main` (or `dev`): `feat/<app>-<slug>`, `fix/<app>-<issue>`, `perf/<app>-<slug>`, `docs/<slug>`, or `chore/<slug>`.
2. Keep commits atomic using **Conventional Commits** (`feat:`, `fix:`, `perf:`, `docs:`, `ci:`, `chore:`) — releases and GitHub build provenance attestations are driven automatically by `semantic-release`.
3. Signed commits (**SSH or GPG**) are encouraged.
4. Never commit APK/APKM/XAPK binaries, signing keystores, `.env` files, API tokens, personal backups, or build outputs (`build/`, `node_modules/`, `__pycache__/`).

### 3. Non-Negotiable Engineering & Security Standards

- **100% Non-Root Production:** Zero dependency on `su`, Magisk, KernelSU, LSPosed/Xposed, `Runtime.exec`, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, or `MANAGE_EXTERNAL_STORAGE`.
- **Zero Prohibited Bypasses:** Preserve paid entitlements (VIP/Pro/Nitro/Diamond/Premium/Super/WARP+), Widevine L1 DRM, Play Billing, Play Integrity, licensed watermarks/anti-tamper (`libluster.so`/`CrackingInterceptor`), View-Once privacy, and fail-closed Chess.com post-game-only fair-play enforcement.
- **Zero Hardcoded Obfuscation or Hex Resource IDs:** Never hardcode `LX/...`, `Lp/...`, or `0x7f......` IDs. Always use structural fingerprints and dynamic resource resolution.
- **D8/R8 & ART Verification Safety:**
  - Guard every `RETURN_VOID` hook referencing `p0..pN` via `ReturnVoidSafety.kt` / `ReturnHookSafety.kt` or entry-capture at index `0` (`ThreadLocal<Deque<WeakReference<...>>>`).
  - Use `invoke-static/range { pN .. pN }` for parameter registers to prevent 4-bit register-overflow `VerifyError`s.
  - Outline all Android API 28–35+ APIs into static nested `Api28`/`Api29`/`Api30`/`Api31`/`Api33` classes guarded by `Build.VERSION.SDK_INT` (zero AnimalSniffer API 26 violations).
  - Keep Discord `bootstrap.js` strictly **7-bit ASCII ES5** (Hermes `HBC98` compatible).
- **Zero Partial Implementations & Reversible Toggles:** Every settings switch must be wired end-to-end and cleanly restore stock behavior when toggled OFF. Offload disk/cache trims to `AtomicBoolean`-guarded background threads and avoid strong `Activity` retention cycles in `WeakHashMap` values.
- **GPL-3.0 §7(b)/(c)/(e) Attribution:** Credit every compatible upstream source (`GPL-3.0`, `MIT`, `Apache-2.0`, `BSD`) with exact commit SHA in [`NOTICE`](../NOTICE). Never copy code from `NOASSERTION`/`NONE` repositories — write clean-room implementations instead.

### 4. Mandatory Local Verification Pipeline

Run all three verification stages before opening a Pull Request:

1. **Gradle Build, Unit Tests, AnimalSniffer API 26 & Catalog Generation:**
   ```bash
   ./gradlew test :patches:buildAndroid :patches:checkAndroidApi :patches:generatePatchesList --no-daemon
   ```
2. **All 9 Automated Quality & Safety Gates (Enforced in CI):**
   ```bash
   python3 scripts/portfolio_quality_gate.py --root . --strict-warnings
   python3 scripts/feature_gap_gate.py --root . --strict
   python3 scripts/localization_quality_gate.py --root . --strict
   python3 scripts/support_center_gate.py --root . --strict
   python3 scripts/verify_return_hooks_audit.py --root . --strict
   node scripts/test_discord_bootstrap.mjs
   python3 scripts/test_device_coordinator.py
   python3 scripts/test_crash_triage_engine.py
   python3 scripts/test_diagnostic_processor.py
   ```
3. **Real Stock APK & Dual-Device ART Verification (for bytecode / UI changes):**
   - Patch a genuine official stock APK with Morphe CLI `--validate` (**never `--force`**) and confirm `apksigner verify`.
   - Verify install, strict ART `dex2oat` verification (`scripts/art_verify_gate.py`, `0` `VerifyError`s), live ON/OFF toggling, and `0` fatal Logcat crashes on both physical ARM64 Android and a genuine non-root (`su = NO_SU`) environment (using `scripts/device_coordinator.py` for exclusive FIFO locking).

### 5. Opening a Pull Request
Complete every section of [`.github/PULL_REQUEST_TEMPLATE.md`](PULL_REQUEST_TEMPLATE.md) with exact target versions, test outputs, and runtime verification evidence.
