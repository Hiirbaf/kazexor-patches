# Threads X0R (`com.instagram.barcelona`) — Verification & Test Results

> **Verified Official Stock Baselines (`457.0.0.57.74`, `minSdk 28`, `targetSdk 37`):**
> - **ARM64 (`arm64-v8a`, `versionCode 512708498`):** SHA-256 `2fc689721fa6754ee7eaf50a1314e8f3493ae398aa6c367c971531fbf8df9464`
> - **x86_64 (`x86_64`, `versionCode 512708510`):** SHA-256 `d801002d09fa812a413bb0e602d332e63a04945fb2ecfff0189400b3db368334`
>
> **Final Wave 3 Hardened, Signed & Verified Patched APKs (All 3 Passed Morphe `--validate`, `dexdump -c` on all 22 DEX files, `d8 --min-api 28` on new/extension DEXes, `apksigner verify`, and 21/21 `dexdump -d` Wave 3 Bytecode & Manifest Proofs):**
> 1. **`x86_64` Stock-Package Default (`51/51` default patches):** `com.instagram.barcelona` (`vc=512708510`, `181,918,488` bytes, `46` perms) — SHA-256: `5ae831e094adab70743ae8c7f6ba58cd17f5415d8b95d4b41a9f47b388477323`
> 2. **`arm64-v8a` Side-by-Side Clone (`54/54` patches):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=512708498`, `169,290,648` bytes, `46` perms) — SHA-256: `b997029430d43556e599d4da2250ccea8147d80e8c8c26faea1a307939532fe9`
> 3. **`x86_64` ALL-58 Maximum Combination (`58/58` patches = 51 default + all 7 opt-in):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=2147483647`, `182,070,040` bytes, `38` perms — `8` invasive permissions stripped) — SHA-256: `82b5f8a2bccd5259db91829340e2bdfe2564f3d13a4de52c4341136c050507a6`

---

## 1. Automated Build, API Compliance & Unit Tests

| Suite | Command | Result | Details |
| :--- | :--- | :---: | :--- |
| **L10n Codegen & Format Audit** | `python scripts/gen-threads-l10n.py` | **PASS** | Generated `4,473` translations across 11 non-English locales (`ar, de, es, in, it, ko, pt-rBR, ru, tr, vi, zh-rTW`); `vi.tsv` has **563** entries (`0` missing keys, `0` format-specifier mismatches) |
| **Threads Java Extension Unit Tests** | `.\gradlew.bat :extensions:threads:test` | **PASS (`13/13`)** | `ThreadsX0rUnitTest`: all 11 Wave 1–2 tests PLUS Wave 3 `wave3Socks5ProxySnapshotRestoreAndSummary` (SOCKS5/HTTP property & `ProxySelector` snapshot/restore + `safeEndpointSummary`) and `wave3MediaSpoilerHdrDefaultAndFeedUnitCoverage` (`SpoilerReveal.revealMediaFlag*`, `HdrClampHook`, all 7 new `FeedAds` `LX/3AH;` units, `zaxor_threads_proxy_type` backup exclusion, Wave 3 VI strings) |
| **Android Build + AnimalSniffer API 26** | `.\gradlew.bat :patches:buildAndroid` | **PASS** | R8-minified `extensions/threads.mpe`, compiled all 58 Kotlin patches, `:patches:checkAndroidApi` (`0` violations) |
| **Repository Kotlin Unit Suite** | `.\gradlew.bat :patches:test` | **PASS** | Full repository patch test suite green |

---

## 2. Bytecode, DEX, Manifest & Non-Root Purity Verification (Wave 3)

| Build Configuration | Applied Patches | Morphe `--validate` | `dexdump -c` (All 22 DEXes) | `d8 --min-api 28` (New/Ext DEXes) | `apksigner verify` | Permissions |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `x86_64` Default (`com.instagram.barcelona`) | **51 / 51** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `arm64-v8a` Clone (`com.instagram.barcelona.zaxor`) | **54 / 54** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `x86_64` ALL-58 Combo (`com.instagram.barcelona.zaxor`) | **58 / 58** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `38` (`-8` stripped) |

### Post-Patch `dexdump -d` & Manifest Structural Proofs (`all58.apk`, **21/21 PASS**)
- `manifest_barcelona_unspecified_orientation` & `manifest_barcelona_resizeable`: **`true`**
- `manifest_landscape_relaxed_activities_ge_14`: **`true`** (**`16 / 16`** browsing/modal/webview/URL/share/login activities relaxed with `screenOrientation=-1` & `resizeableActivity=true`, camera/ID scanners preserved)
- `dm_read_receipt_guard_and_callback`: **`true`** (`LX/8qv;->EjH` calls `DmGhostMode.blockReadReceipt()` → `LX/QmL;.E9G(null)`)
- `dm_active_beacon_guard_and_callback`: **`true`** (`LX/8xj;->EjH` calls `DmGhostMode.blockReadReceipt()` → `LX/QmL;.E9G(null)`)
- `dm_chat_repo_mark_read_hooked`: **`true`** (**4th layer**: `ChatRepository.A0a(String)` calls `DmGhostMode.blockReadReceipt()`)
- `dm_typing_indicator_hooked`: **`true`** (`DmGhostMode.blockTypingIndicator()`)
- `hdr_all_5_apis_hooked`: **`true`** (`11` call sites across all 5 HDR APIs: `Window.setColorMode` `4`, `Window.setDesiredHdrHeadroom` `2`, `SurfaceView.setDesiredHdrHeadroom` `1`, `SurfaceControl$Transaction.setDesiredHdrHeadroom` `1`, `SurfaceControl$Transaction.setExtendedRangeBrightness` `3`)
- `haptic_view_and_vibrator_hooked`: **`true`** (`33` `View.performHapticFeedback` + `11` `Vibrator.vibrate` = **`44`** call sites intercepted)
- `media_spoiler_pando_hooked`, `media_spoiler_graphql_hooked`, `media_spoiler_drafts_untouched`: **`true`** (`LX/1j7;->DYF` + `2` GraphQL `is_spoiler_media` `0xb71778d2` hooks + `SpanUtil::addSpoilerAnnotation`, with `DraftsPreviewRepository` untouched)
- `media_player_looping_hooked`: **`true`** (`1` `HeroServicePlayer.setLooping` + `6` `MediaPlayer.setLooping`)
- `double_back_api33_guard_present`: **`true`** (`DoubleBackExit.syncBackInvokedCallback` + D8-outlined `DoubleBackExit$Api33BackGuard$$ExternalSyntheticApiModelOutline0..4` → `registerOnBackInvokedCallback`)
- `verified_badge_compose_inline_hooked`, `verified_badge_6kb_a02_NOT_hooked`, `verified_badge_5te_hooked`: **`true`** (`LX/6wR;->A00` & `LX/5TE;->A00` hooked, `LX/6KB;->A02` untouched)
- `feed_filter_genai_wired_to_A1f_and_BOG`: **`true`** (`FeedPostFilter.mediaGenAiMethod` calls `Media.A1f()` → `LX/9el;.BOG()`)
- `window_security_surface_hook_defined` & `window_security_setFlags_callers_found`: **`true`** (`9` `Window.setFlags` callers)
- `non_root_extension_pure`: **`true`** (`0` occurrences of `su`, `Runtime.exec`, `ProcessBuilder`, Xposed, Frida, Magisk, `SYSTEM_ALERT_WINDOW`, or `MANAGE_EXTERNAL_STORAGE` in extension DEX)
- `Disable analytics`: `matched PIGEON, DEFAULT, MQTT; missing none.`

---

## 3. Real-Device FIFO-Coordinated Deep E2E Verification (Wave 2 + Wave 3)

All device tests executed strictly through `scripts/device_coordinator.py` under exclusive FIFO leases (`C:\Users\KazeLAB\.gemini\shared-device-coordinator`), with every lease released cleanly (`PASSED`).

### 3A. Genuine Non-Root Android 12 (`127.0.0.1:16544`, `ASUS_AI2205_A`, API 32, `x86_64`, `uid=2000`, `su: inaccessible or not found`)

| Gate | Wave 3 ALL-58 Clone (`com.instagram.barcelona.zaxor`, job `threads-x0r-wave3-7f8953db9d`) |
| :--- | :--- |
| Streamed Non-Root Install (`adb install -r`) | **PASS** (`Success`, `non_root_confirmed=true`) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) |
| Cold Launch & `zaxor-threads://settings` Deep Link (100% Vietnamese) | **PASS** (PID `3712`, `Threads X0R`, all 9 categories visible) |
| **Display Category** (`Màn hình & Hiển thị`): `Keep screen awake` + `OLED Night Dimmer` + `HDR` row | **PASS** (`hdr_row_visible=True`, `Keep screen awake` `active_when_on=True` → `cleared_when_off=True` via `dumpsys window windows`, `OLED Night Dimmer` toggled ON/OFF cleanly) |
| **Security Category**: `Recents Privacy Shield` + **Wave 3 Proxy Protocol (HTTP/SOCKS5) & Test Connection** | **PASS** (`secure_on=2/2` windows → `secure_off=0/2`, `allowSS_disabled=True` → `reenabled=True`; **`Giao thức Proxy` (`HTTP / HTTPS (Tigon + JVM)`) & `Kiểm tra kết nối Proxy` both verified rendered**) |
| **Security Category**: **Full App Lock Lifecycle & Bypass Immunity** (Wave 2 `threads-x0r-applock-71918291e3`) | **PASS** (`pin_saved=True`, `pbkdf2=True`, `timeout_immediate=True` → `KEYCODE_HOME` + relaunch → `lock_shown=True`, `settings_dismissed=True`, `flag_secure=True` → `deeplink_bypass_blocked=True` → wrong PIN rejected → correct PIN unlocked + `deferred_settings=True` → auth-gated disable `True`) |
| **Appearance Category**: `Dark Surface Palette` + Restart-Pending Bar (Wave 2) | **PASS** (`pure_black_enabled=True`, `palette_picked=True`, `restart_bar_shown=True`) |
| Live Search (`"OLED"`), Local Session Stats (live hook counters), Force-Stop Persistence | **PASS** (`live_search_oled=True`, live `HookStatus` counts rendered across 15 families, `vietnamese_active=True`, relaunch PID `7994`) |
| Full-Session Logcat Audit (Threads X0R Wave 3) | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`, `41` extension/lifecycle log lines) |

### 3B. Physical ARM64 Android 15 Device (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, `arm64-v8a`)
*(Physical phone was disconnected during Wave 3; Wave 3 `arm64-v8a` clone `b9970294...` passed all 4 static/DEX/d8/signature gates, building on Wave 2 live ARM64 verification below.)*

| Gate | Side-by-Side ARM64 Clone (`com.instagram.barcelona.zaxor`, 54 patches) |
| :--- | :--- |
| FIFO Queue Coordination | **PASS** (queued cleanly behind sibling job, acquired `threads-x0r-wave2-f52951fcb2`, released `PASSED`) |
| Streamed Install (`adb install -r`) | **PASS** (`Success`, standard unprivileged user install) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) |
| Cold Launch & Deep Link `zaxor-threads://settings` | **PASS** (PID `22741`, 100% Vietnamese `Threads X0R` overview rendered cleanly) |
| Force-Stop & Relaunch Persistence | **PASS** (PID `24776`, Vietnamese UI intact) |
| Full-Session Logcat Audit | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`, `226` extension/lifecycle log lines) |
| User's Existing `com.instagram.barcelona` Protection | **PASS** (`user_threads_untouched: true` — verified identical before & after) |
