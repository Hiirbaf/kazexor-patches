# Threads X0R (`com.instagram.barcelona`) — Verification & Test Results

> **Verified Official Stock Baselines (`457.0.0.57.74`, `minSdk 28`, `targetSdk 37`):**
> - **ARM64 (`arm64-v8a`, `versionCode 512708498`):** SHA-256 `2fc689721fa6754ee7eaf50a1314e8f3493ae398aa6c367c971531fbf8df9464`
> - **x86_64 (`x86_64`, `versionCode 512708510`):** SHA-256 `d801002d09fa812a413bb0e602d332e63a04945fb2ecfff0189400b3db368334`
>
> **Final Signed & Verified Patched APKs (All 3 Passed Morphe `--validate`, `dexdump -c` on all 22 DEX files, `d8 --min-api 28` on new/extension DEXes, and `apksigner verify`):**
> 1. **`x86_64` Stock-Package Default (`51/51` default patches):** `com.instagram.barcelona` (`vc=512708510`, `181,836,568` bytes, `46` perms) — SHA-256: `71d82ff40372f0556d3c99f6453eb2d5a7d3af0f63ba7053d295c7118b774800`
> 2. **`arm64-v8a` Side-by-Side Clone (`54/54` patches):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=512708498`, `169,208,728` bytes, `46` perms) — SHA-256: `e3130d6f8f02a4990ec3106e26f7c28f28d5f5f6066f3ce1b8428692e42a27d8`
> 3. **`x86_64` ALL-58 Maximum Combination (`58/58` patches = 51 default + all 7 opt-in):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=2147483647`, `182,004,504` bytes, `38` perms — `8` invasive permissions stripped) — SHA-256: `a0663316aec63abe6287d99585104a353ff149a8f175833b6d68c77f93f69d2e`

---

## 1. Automated Build, API Compliance & Unit Tests

| Suite | Command | Result | Details |
| :--- | :--- | :---: | :--- |
| **L10n Codegen & Format Audit** | `python scripts/gen-threads-l10n.py` | **PASS** | Generated `4,449` translations across 11 non-English locales (`ar, de, es, in, it, ko, pt-rBR, ru, tr, vi, zh-rTW`); `vi.tsv` has **539** entries with `0` missing upstream keys and `0` format-specifier mismatches |
| **Threads Java Extension Unit Tests** | `.\gradlew.bat :extensions:threads:test` | **PASS** | All JUnit tests in `ThreadsX0rUnitTest` passed (57 `PatchFamily` ↔ `SettingsStatus` reflection check, Vietnamese catalog, `FeedPostFilter` keywords/hashtags/mentions/regex/malformed regex, `ShareDomainSettings` + `LinkCleaner`, 6 Dark Palettes + Accent presets, `ThreadsAppLock` salted SHA-256 PIN, `ThreadsProxy` validation, night dimmer math, font scale clamp, cache byte formatting, `%` `ListPreference` regression guard) |
| **Android Build + AnimalSniffer API 26** | `.\gradlew.bat :patches:buildAndroid` | **PASS** | R8-minified `extensions/threads.mpe`, compiled all 58 Kotlin patches, `:patches:checkAndroidApi` (`0` violations) |
| **Repository Kotlin Unit Suite** | `.\gradlew.bat :patches:test` | **PASS** | Full repository patch test suite green |

---

## 2. Bytecode, DEX, Signature & Manifest Verification (3 APK Matrix)

| Build Configuration | Applied Patches | Morphe `--validate` | `dexdump -c` (All 22 DEXes) | `d8 --min-api 28` (New/Ext DEXes) | `apksigner verify` | Permissions |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `x86_64` Default (`com.instagram.barcelona`) | **51 / 51** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `arm64-v8a` Clone (`com.instagram.barcelona.zaxor`) | **54 / 54** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `x86_64` ALL-58 Combo (`com.instagram.barcelona.zaxor`) | **58 / 58** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `38` (`-8` stripped) |

*Note: `Disable analytics` verified live during patching: `matched PIGEON, DEFAULT, MQTT; missing none.`*

---

## 3. Real-Device FIFO-Coordinated E2E Verification

All device tests executed strictly through `scripts/device_coordinator.py` under exclusive FIFO leases (`C:\Users\KazeLAB\.gemini\shared-device-coordinator`), with every lease released cleanly (`PASSED`).

### 3A. Genuine Non-Root Android 12 (`127.0.0.1:16544`, `ASUS_AI2205_A`, API 32, `x86_64`, `uid=2000`, `which su` absent)

| Gate | Stock Default 51 (`com.instagram.barcelona`) | ALL-58 Clone Coexistence (`com.instagram.barcelona.zaxor`) |
| :--- | :--- | :--- |
| Streamed Non-Root Install (`adb install -r`) | **PASS** (`Success`) | **PASS** (`Success`, coexisting beside stock package) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) | **PASS** (`Success`) |
| Cold Launch | **PASS** (PID `3643`) | **PASS** (PID `5120`) |
| `zaxor-threads://settings` Deep Link & 100% Vietnamese UI | **PASS** (`Threads X0R`, `Phiên bản 1.31.0 cho Threads 457.0.0.57.74`, `Quyền riêng tư`, `Bảo mật`, `Bảng tin`, `Bình luận`, `Bài viết`, `Liên kết`, `Tải xuống`, `Giao diện`, `Màn hình & Hiển thị`) | **PASS** (all categories visible in 100% Vietnamese) |
| Risk Notice Dismiss (`Đã hiểu`) | **PASS** | **PASS** |
| Category Navigation & Live Toggles (`Privacy`, `Security`, `Feed`, `Posts`, `Appearance`) | **PASS** (opened all pages, verified `PIGEON, DEFAULT, MQTT` analytics coverage, verified `100%` `ThemedListRow` without crash, toggled switches ON & OFF) | **PASS** (same full verification on ALL-58 build) |
| Live Search Regression (`"OLED"`) | **PASS** (`ok=True`, `0` crashes) | **PASS** (`ok=True`, `0` crashes) |
| Utilities Page (`Tạm dừng, sao lưu & chẩn đoán`) | **PASS** (Language Switcher, Session Filter Stats, Cache Cleaner showing `Bộ đệm hiện tại: 5.4 KB`, Master Pause, JSON Export/Import) | **PASS** |
| Force-Stop & Cold Relaunch Persistence | **PASS** (PID `4702`, Vietnamese UI & preferences intact) | **PASS** (PID `6240`, Vietnamese UI & preferences intact) |
| Full-Session Logcat Audit | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`) | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`) |

### 3B. Physical ARM64 Android 15 Device (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, `arm64-v8a`)

| Gate | Side-by-Side ARM64 Clone (`com.instagram.barcelona.zaxor`, 54 patches) |
| :--- | :--- |
| FIFO Queue Coordination | **PASS** (queued cleanly behind active sibling jobs, acquired `threads-x0r-f80fa2dec4`, released `PASSED`) |
| Streamed Install (`adb install -r`) | **PASS** (`Success`, standard unprivileged user install) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) |
| Cold Launch & Deep Link `zaxor-threads://settings` | **PASS** (PID `16416`, 100% Vietnamese `Threads X0R` overview rendered cleanly) |
| Force-Stop & Relaunch Persistence | **PASS** (PID `18325`, Vietnamese UI intact) |
| Full-Session Logcat Audit | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`, `246` extension/lifecycle log lines) |
| User's Existing `com.instagram.barcelona` Protection | **PASS** (`user_threads_untouched: true` — verified unchanged before & after) |
