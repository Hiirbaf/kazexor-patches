# ChatGPT Final Verification & Real-Device Test Results

## Artifact Integrity & SHA-256 Checksum Binding (Section 8)
All verification metrics below correspond directly to the **final hardened build** (`2026-12-06T06:53:03+07:00`, post security-audit & code-review remediation):

| Artifact | Package | Patches | Stock Base SHA-256 | Final Signed Base SHA-256 |
|---|---|---|---|---|
| **Artifact A (Primary Stable)** | `com.openai.chatgpt` (`1.2026.335`) | `29` (28 default-ON + AMOLED) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | `e5905e4b39eeb1dab9def8c1d87afc6dac1882830ae555962a2e319f0e5ae443` |
| **Artifact B (Opt-In Suite)** | `com.openai.chatgpt` (`1.2026.335`) | `11` (Settings, AMOLED, Custom UI/Mono Fonts, minSdk=30, Custom Name, Strip Mic/Cam & Loc/Contacts/Phone, SSL Pinning, Spoof Sig, Spoof Installer) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | `a6d594e64aed5c748340bfceb3855d31734c0e9763ef8f03f4bd58aeb7a53916` |
| **Batch C (Clone + GmsCore Dry-Run)** | `com.openai.chatgpt.zaxor` | `4` (Settings, Clone, GmsCore, Spoof Sig) | `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e` | Dry-run `PASS=4 FAIL=0` |

Signed companion split APKs (`zipalign -p -f 4` + `apksigner verify --print-certs`):
- `split_config.arm64_v8a.apk`: `0e712785c4647ce4c84db3f63eed771e3d0e367035538c6140f9867884557b74`
- `split_config.vi.apk`: `6a6843ec3f995d3d9469a87df91a35ae5e09b3ed25f18a2c57ec8076b89b6ba9`
- `split_config.xxhdpi.apk`: `aeb4c965889b11b9f916f48f878cfa68ddf3b711b77b0edc6a8b35184afc5961`

## Build, Unit & Contract Gates
- **Java Extension Tests (`:extensions:chatgpt:test`)**: **16 / 16 PASSED** (includes security regressions for Master Pause `isFeatureEnabled()`, Statsig cache invalidation, CSP + `&#39;` HTML escaping, AMOLED nested struct remap, `SafeVibrator`, `RegionSpoof`, `AppLock` timeout, `PlayCore` filter).
- **Kotlin Contract Sync Tests (`:patches:test`)**: **PASSED** (verifies all 40 patches, 39 1:1 Java/Kotlin feature IDs, all 14 `applyChatGptDefault` keys, and DEX bridge signatures).
- **Morphe Bundle & Metadata (`:patches:buildAndroid`, `:patches:generatePatchesList`)**: **PASSED** (`154 patches` across `3 apps`: ChatGPT `40`, Locket `57`, Zalo `57`).
- **Shared-Device FIFO Coordinator Tests (`tools/device-coordinator/test_device_coordinator.py`)**: **3 / 3 PASSED** (FIFO ordering, duplicate prevention, stale token rejection, dead-active & dead-queued-head crash recovery, 4-thread contention, ADB flag/subcommand security denylist, `KAZEXOR_LEASE_TOKEN`).

## Real-Device Test Results (Xiaomi 12T Pro `49d8c506`, Android 15 SDK 35)
Executed under exclusive ownership lease via `tools/device-coordinator/device_coordinator.py` (`job-1796514783-1519c4d8`, cleanly released with `active_lease: null, queue: []`).

### Performance & Stability
- **Artifact A Install (`adb install-multiple`)**: `Success` (`versionCode=2633508`, `versionName=1.2026.335`, `minSdk=32`, `targetSdk=37`)
- **Cold Launch Time**: `528 ms` (`WaitTime=533 ms`) [prior run: `418 ms`]
- **Warm Launch Time**: `0 ms` (`WaitTime=9 ms`, delivered to top instance)
- **Process Runtime UID**: `10308 (u0_a308)` — standard unprivileged Android app UID (NOT root)
- **Memory Footprint (`dumpsys meminfo`)**: `Native Heap = 21,324 KB`, `Dalvik Heap = 28,868 KB`, `TOTAL PSS = 355,596 KB` (~347 MB, normal for Compose + Valdi + KMP runtime)
- **Logcat Fatal Crash / VerifyError / NoSuchMethodError Count**:
  - Primary Stable Phase (4,879 filtered lines): **`0` fatals**
  - Opt-In Suite Phase (Artifact B): **`0` fatals** (`Cold=450 ms`)
  - Final Restored Primary Stable Smoke Phase (`PID=12296`): **`0` fatals**

### Verified Live Runtime Assertions
- `settings_activity_non_exported_verified`: **`true`** (Android rejected external `am start` to `ChatGptSettingsActivity`)
- `settings_hub`: `has_title=true`, `has_pause_pill=true`, `has_prompt_library=true`, `has_statsig_explorer=true`, `has_local_analytics=true`, `has_code_extractor=true`, `applied_count_reported=28`, `statsig_gates_seen_live=2`
- `window_and_amoled`:
  - `off_has_keep_screen_on=false` -> `on_has_keep_screen_on=true` (`KEEP_SCREEN_ON`)
  - `off_has_secure=false` -> `on_has_secure_block=true` (`SECURE`) -> `on_allow_clears_secure=true`
  - `on_has_preferred_mode_120hz=true` (`preferredRefreshRate=120.00001 preferredDisplayMode=2`)
  - `on_immersive_hides_bars=true` (`bhv=SHOW_TRANSIENT_BARS_BY_SWIPE`, `statusBars navigationBars` hidden)
  - `on_landscape_orientation=true` (`2712x1220`, `land`, `ROTATION_90`)
  - `master_pause_reverts_flags=true`
  - AMOLED Pixel Telemetry (`1220x2712`, 30,702 grid samples):
    - Stock Dark: `#000000 = 87.76%`, `#0d0d0d = 0.37%`, `#050914 = 0.00%`
    - AMOLED Pure Black: `#000000 = 88.06%`, `#0d0d0d = 0.07%`, `#050914 = 0.00%`
    - AMOLED Midnight Navy: `#000000 = 87.76%`, `#050914 = 0.30%`, `#0d0d0d = 0.07%`
- `optin_suite` (Artifact B):
  - `minSdk_30_verified=true`
  - `stripped_camera=true`, `stripped_mic=true`, `stripped_location=true`, `stripped_contacts=true`, `stripped_phone=true`
  - `process_alive=true`, `settings_dialog_rendered=true`, `fatal_count=0`
