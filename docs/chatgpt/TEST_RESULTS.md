# ChatGPT Final Verification & Real-Device Test Results

## Artifact Integrity & SHA-256 Checksum Binding (Section 8 & Section 29)
All verification metrics below are cryptographically bound to the **final hardened `v1.0.3` build** (`2026-12-06T07:11:39+07:00`, post security re-audit `PASS` & `FontEngine.kt` `BUG-017` ART verifier remediation):

| Artifact | Package | Patches | Stock Base SHA-256 | Final Signed Base SHA-256 |
|---|---|---|---|---|
| **Artifact A (Primary Stable)** | `com.openai.chatgpt` (`1.2026.335`) | `29` (28 default-ON + AMOLED) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | `715c5eae000324cbb9e54d4918277a32617f314ccd89ee4094388e39562df612` |
| **Artifact B (Opt-In Suite)** | `com.openai.chatgpt` (`1.2026.335`) | `11` (Settings, AMOLED, Custom UI/Mono Fonts, minSdk=30, Custom Name, Strip Mic/Cam & Loc/Contacts/Phone, SSL Pinning, Spoof Sig, Spoof Installer) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | `eae7d8022b60907a3a387f490ddce95e3249467915e9e44e4c99170b1a412b19` |
| **Artifact C (Clone + GmsCore)** | `com.openai.chatgpt.zaxor` (`1.2026.335`) | `4` (Settings, Clone, GmsCore, Spoof Sig — zipaligned, signed & `aapt2`-badged) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | `dd565eaa7f1fb2758ede69171f6465ca37ec1e184fa743fc70fa9ba958039964` |

Signed companion split APKs (`zipalign -p -f 4` + `apksigner verify --print-certs`):
- `split_config.arm64_v8a.apk`: `0e712785c4647ce4c84db3f63eed771e3d0e367035538c6140f9867884557b74`
- `split_config.vi.apk`: `6a6843ec3f995d3d9469a87df91a35ae5e09b3ed25f18a2c57ec8076b89b6ba9`
- `split_config.xxhdpi.apk`: `aeb4c965889b11b9f916f48f878cfa68ddf3b711b77b0edc6a8b35184afc5961`

## Build, Unit & Contract Gates
- **Java Extension Tests (`:extensions:chatgpt:test`)**: **16 / 16 PASSED** (includes security regressions for Master Pause `isFeatureEnabled()`, Statsig cache invalidation, CSP + `&#39;` HTML escaping, AMOLED nested struct remap, `SafeVibrator`, `RegionSpoof`, `AppLock` timeout, `PlayCore` filter).
- **Kotlin Contract Sync Tests (`:patches:test`)**: **PASSED** (verifies all 40 patches, 39 1:1 Java/Kotlin feature IDs, all 14 `applyChatGptDefault` keys, and DEX bridge signatures).
- **Morphe Bundle & Metadata (`:patches:buildAndroid`, `:patches:generatePatchesList`)**: **PASSED** (`patches-1.0.3.mpp`, `154 patches` across `3 apps`: ChatGPT `40`, Locket `57`, Zalo `57`).
- **Shared-Device FIFO Coordinator Tests (`tools/device-coordinator/test_device_coordinator.py`)**: **3 / 3 PASSED** (FIFO ordering, duplicate prevention, stale token rejection, dead-active & dead-queued-head crash recovery, 4-thread contention, ADB flag/subcommand security denylist, `KAZEXOR_LEASE_TOKEN`).

## Real-Device Test Results (Xiaomi 12T Pro `49d8c506`, Android 15 SDK 35)
Executed under exclusive ownership lease via `tools/device-coordinator/device_coordinator.py` (`job-1796515899-d3980cf8`, `status: COMPLETED`, cleanly released and handed off in FIFO order to the next queued host project).

### Performance & Stability
- **Artifact A Install (`adb install-multiple`)**: `Success` (`versionCode=2633508`, `versionName=1.2026.335`, `minSdk=32`, `targetSdk=37`)
- **Cold Launch Time**: `538 ms` (`WaitTime=548 ms`) [Final restore: `442 ms`]
- **Warm Launch Time**: `0 ms` (`WaitTime=9 ms`, delivered to top instance)
- **Process Runtime UID**: `10317 (u0_a317)` / Final restore `10319 (u0_a319)` — standard unprivileged Android app UID (NOT root)
- **Memory Footprint (`dumpsys meminfo`)**: `Native Heap = 21,200 KB`, `Dalvik Heap = 28,900 KB`, `TOTAL PSS = 354,401 KB` (~346 MB, normal for Compose + Valdi + KMP runtime)
- **Logcat Fatal Crash / VerifyError / NoSuchMethodError Count**:
  - Primary Stable Phase (7,065 filtered lines): **`0` fatals**
  - Opt-In Suite Phase (Artifact B, 1,040 filtered lines): **`0` fatals** (`Cold=358 ms`)
  - Final Restored Primary Stable Smoke Phase (`PID=12180`, 1,037 filtered lines): **`0` fatals**

### Verified Live Runtime Assertions
- `settings_activity_non_exported_verified`: **`true`** (Android rejected external `am start` to `ChatGptSettingsActivity`)
- `settings_hub_live_ui_xml`:
  - **English (`ui_settings_en.xml`)**: `ChatGPT X0R`, `KazeXor v1.0.3 · 28 patches active`, `EN`, `ACTIVE`, `POWER TOOLS`, `Prompt Library & Quick Templates`, `Search & Export Local Chats`, `Bulk Backup All Cached Chats`, `Extract Code Blocks (Current Chat)`, `Local Chat Analytics`, `Statsig Feature Flag Explorer (2 seen / 0 set)`, `Backup / Restore ChatGPT X0R Settings`, `Diagnostic Logs (4)`
  - **Vietnamese (`ui_settings_vi.xml`)**: `ChatGPT X0R`, `KazeXor v1.0.3 · 28 bản vá đã cài`, `VI`, `ĐANG BẬT`, `CÔNG CỤ NHANH`, `Thư viện Prompt & Mẫu nhanh`, `Tìm kiếm & Xuất lịch sử chat cục bộ`, `Sao lưu hàng loạt toàn bộ chat`, `Trích xuất khối mã nguồn (Chat hiện tại)`, `Thống kê lịch sử chat cục bộ`, `Trình duyệt cờ tính năng Statsig (1 thấy / 0 ép)`, `Nhật ký chẩn đoán (4)`
  - **Live Toggle (`ui_settings_no_prompt.xml`, `cg_prompt_library=false`)**: `Prompt Library & Quick Templates` row removed live while remaining Power Tools & `Hide ads [Live]` (`checked="true"`) remained intact
- `window_and_amoled`:
  - `off_has_keep_screen_on=false` -> `on_has_keep_screen_on=true` (`KEEP_SCREEN_ON`)
  - `off_has_secure=false` -> `on_has_secure_block=true` (`SECURE`) -> `on_allow_clears_secure=true`
  - `on_has_preferred_mode_120hz=true` (`preferredRefreshRate=120.00001 preferredDisplayMode=2`)
  - `on_immersive_hides_bars=true` (`SHOW_TRANSIENT_BARS_BY_SWIPE`, `statusBars navigationBars` hidden)
  - `on_landscape_orientation=true` (`2712x1220`, `land`, `ROTATION_90`)
  - `master_pause_reverts_flags=true` (`KEEP_SCREEN_ON` & `SECURE` cleared immediately)
  - AMOLED Pixel Telemetry (`1220x2712`, 30,702 grid samples):
    - Stock Dark: `#000000 = 87.78%`, `#0d0d0d = 0.37%`, `#050914 = 0.00%`
    - AMOLED Pure Black: `#000000 = 88.08%`, `#0d0d0d = 0.07%`, `#050914 = 0.00%`
    - AMOLED Midnight Navy: `#000000 = 87.78%`, `#050914 = 0.30%`, `#0d0d0d = 0.07%`
- `optin_suite` (Artifact B, post `BUG-017` `FontEngine.kt` fix):
  - `minSdk_30_verified=true`
  - `stripped_camera=true`, `stripped_mic=true`, `stripped_location=true`, `stripped_contacts=true`, `stripped_phone=true`
  - `Cold=358 ms`, `process_alive=true`, `settings_dialog_rendered=true`, `fatal_count=0`
- `artifact_c_badging` (`Clone + GmsCore + Spoof Signature`):
  - `package: name='com.openai.chatgpt.zaxor' versionCode='2633508' versionName='1.2026.335'`, `application-label:'ChatGPT X0R'`, `PASS=4 FAIL=0`
