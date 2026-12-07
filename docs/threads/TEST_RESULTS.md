# Threads X0R (`com.instagram.barcelona`) — Verification & Test Results

> **Verified Official Stock Baselines (`457.0.0.57.74`, `minSdk 28`, `targetSdk 37`):**
> - **ARM64 (`arm64-v8a`, `versionCode 512708498`):** SHA-256 `2fc689721fa6754ee7eaf50a1314e8f3493ae398aa6c367c971531fbf8df9464`
> - **x86_64 (`x86_64`, `versionCode 512708510`):** SHA-256 `d801002d09fa812a413bb0e602d332e63a04945fb2ecfff0189400b3db368334`
>
> **Final Wave 2 Hardened, Signed & Verified Patched APKs (All 3 Passed Morphe `--validate`, `dexdump -c` on all 22 DEX files, `d8 --min-api 28` on new/extension DEXes, `apksigner verify`, and 12/12 `dexdump -d` Wave 2 Bytecode Proofs):**
> 1. **`x86_64` Stock-Package Default (`51/51` default patches):** `com.instagram.barcelona` (`vc=512708510`, `181,852,952` bytes, `46` perms) — SHA-256: `4f86700a3d1eb6c45834eda39626e4abcfa88658a31bdf89fd746e6546fbace7`
> 2. **`arm64-v8a` Side-by-Side Clone (`54/54` patches):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=512708498`, `169,204,632` bytes, `46` perms) — SHA-256: `590d71b3ac2839ad089cd26829589550bbbd89fecf9663218d034f192f2447a2`
> 3. **`x86_64` ALL-58 Maximum Combination (`58/58` patches = 51 default + all 7 opt-in):** `com.instagram.barcelona.zaxor` (`"Threads X0R"`, `vc=2147483647`, `182,004,504` bytes, `38` perms — `8` invasive permissions stripped) — SHA-256: `064501825fd20340271183e964eea7497e4e7171a4b1faaa3f2f0f873a310849`

---

## 1. Automated Build, API Compliance & Unit Tests

| Suite | Command | Result | Details |
| :--- | :--- | :---: | :--- |
| **L10n Codegen & Format Audit** | `python scripts/gen-threads-l10n.py` | **PASS** | Generated `4,461` translations across 11 non-English locales (`ar, de, es, in, it, ko, pt-rBR, ru, tr, vi, zh-rTW`); `vi.tsv` has **551** entries (`0` missing keys, `0` format-specifier mismatches) |
| **Threads Java Extension Unit Tests** | `.\gradlew.bat :extensions:threads:test` | **PASS (`11/11`)** | `ThreadsX0rUnitTest`: PBKDF2-HMAC-SHA256 + legacy SHA-256 transparent upgrade + pause immunity, `SettingsBackup` security-boundary exclusion, `DiagnosticRedactor` + `Setting.toString()` secret redaction, `ThreadsProxy` system-proxy non-clobbering & host/port validation, `ShareDomainSettings` RFC 1123 + `LinkCleaner` `/share/<code>` interaction, `FeedPostFilter` regex-comma preservation & GenAI method filtering, `VerifiedBadges.shouldSuppressInlineId`, `MediaCacheCleaner` NIO containment, `PatchFamily` unique ownership, Vietnamese catalog, `%` escaping |
| **Android Build + AnimalSniffer API 26** | `.\gradlew.bat :patches:buildAndroid` | **PASS** | R8-minified `extensions/threads.mpe`, compiled all 58 Kotlin patches, `:patches:checkAndroidApi` (`0` violations) |
| **Repository Kotlin Unit Suite** | `.\gradlew.bat :patches:test` | **PASS** | Full repository patch test suite green |

---

## 2. Bytecode, DEX, Manifest & Non-Root Purity Verification (Wave 2)

| Build Configuration | Applied Patches | Morphe `--validate` | `dexdump -c` (All 22 DEXes) | `d8 --min-api 28` (New/Ext DEXes) | `apksigner verify` | Permissions |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `x86_64` Default (`com.instagram.barcelona`) | **51 / 51** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `arm64-v8a` Clone (`com.instagram.barcelona.zaxor`) | **54 / 54** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `46` |
| `x86_64` ALL-58 Combo (`com.instagram.barcelona.zaxor`) | **58 / 58** | **PASS** | **PASS (`0` errors)** | **PASS (`0` errors)** | **Verifies** | `38` (`-8` stripped) |

### Post-Patch `dexdump -d` & Manifest Structural Proofs (`all58.apk`, **12/12 PASS**)
- `manifest_barcelona_unspecified_orientation`: **`true`** (`BarcelonaActivity` `screenOrientation=-1`)
- `manifest_barcelona_resizeable`: **`true`** (`resizeableActivity=true`)
- `dm_read_receipt_guard_and_callback`: **`true`** (`LX/8qv;->EjH` calls `DmGhostMode.blockReadReceipt()` → `LX/QmL;.E9G(null)` before `return-void`)
- `dm_active_beacon_guard_and_callback`: **`true`** (`LX/8xj;->EjH` calls `DmGhostMode.blockReadReceipt()` → `LX/QmL;.E9G(null)` before `return-void`)
- `dm_typing_indicator_hooked`: **`true`** (`DmGhostMode.blockTypingIndicator()`)
- `verified_badge_compose_inline_hooked`: **`true`** (`LX/6wR;->A00` calls `VerifiedBadges.shouldSuppressInlineId(String)`)
- `verified_badge_6kb_a02_NOT_hooked`: **`true`** (eliminated Wave 1 false positive)
- `verified_badge_5te_hooked`: **`true`** (`LX/5TE;->A00` calls `VerifiedBadges.show(Z)`)
- `feed_filter_genai_wired_to_A1f_and_BOG`: **`true`** (`FeedPostFilter.mediaGenAiMethod` calls `Media.A1f()` → `LX/9el;.BOG()`)
- `window_security_surface_hook_defined` & `window_security_setFlags_callers_found`: **`true`**
- `non_root_extension_pure`: **`true`** (`0` occurrences of `su`, `Runtime.exec`, `ProcessBuilder`, Xposed, Frida, Magisk, `SYSTEM_ALERT_WINDOW`, or `MANAGE_EXTERNAL_STORAGE` in extension DEX)
- `Disable analytics`: `matched PIGEON, DEFAULT, MQTT; missing none.`

---

## 3. Real-Device FIFO-Coordinated Deep E2E Verification (Wave 2)

All device tests executed strictly through `scripts/device_coordinator.py` under exclusive FIFO leases (`C:\Users\KazeLAB\.gemini\shared-device-coordinator`), with every lease released cleanly (`PASSED`).

### 3A. Genuine Non-Root Android 12 (`127.0.0.1:16544`, `ASUS_AI2205_A`, API 32, `x86_64`, `uid=2000`, `which su` absent)

| Gate | Wave 2 ALL-58 Clone (`com.instagram.barcelona.zaxor`) |
| :--- | :--- |
| Streamed Non-Root Install (`adb install -r`) | **PASS** (`Success`) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) |
| Cold Launch & `zaxor-threads://settings` Deep Link (100% Vietnamese) | **PASS** (`Threads X0R`, all 9 categories visible) |
| **Display Category** (`Màn hình & Hiển thị`): `Keep screen awake` (`FLAG_KEEP_SCREEN_ON`) | **PASS** (`active_when_on=True` → `cleared_when_off=True` verified via `dumpsys window windows`) |
| **Display Category**: `OLED Night Dimmer & Warm Filter` | **PASS** (toggled ON & OFF cleanly, live `SettingsDialog` preview, `0` crashes) |
| **Security Category**: `Recents & Screenshot Privacy Shield` (`FLAG_SECURE`) | **PASS** (`secure_on=2/2` windows — BOTH host Activity AND `SettingsDialog` shielded; `secure_off=0/2`; `Allow screenshots` auto-disabled while ON & re-enabled when OFF) |
| **Security Category**: **Full App Lock Lifecycle & Bypass Immunity** (`threads-x0r-applock-71918291e3`) | **PASS** (`pin_saved=True`, `pbkdf2=True`, `timeout_immediate=True` → `KEYCODE_HOME` + relaunch → **`lock_shown=True` (`Threads X0R đang bị khóa`), `settings_dismissed=True` (`dismissForLock`), `flag_secure=True`** → adversarial `zaxor-threads://settings` while locked **`deeplink_bypass_blocked=True`** → wrong PIN `9999` **`wrong_pin_rejected=True`** (`Mã PIN không đúng. Vui lòng thử lại.`) → correct PIN `2468` **`unlocked=True`, `deferred_settings=True`** → disable App Lock **`disable_prompted_auth=True`, `disabled=True`**) |
| **Appearance Category**: `Dark Surface Palette` + Restart-Pending Bar (Wave 2 HIGH #4) | **PASS** (`pure_black_enabled=True`, `palette_picked=True`, **`restart_bar_shown=True`**) |
| Live Search (`"OLED"`), Utilities (`Stats`, `Cache Cleaner`), Force-Stop Persistence | **PASS** (`live_search_oled=True`, `vietnamese_active=True`, relaunch PID `21534`) |
| Full-Session Logcat Audit (Threads X0R) | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`) |

### 3B. Physical ARM64 Android 15 Device (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, `arm64-v8a`)

| Gate | Side-by-Side ARM64 Clone (`com.instagram.barcelona.zaxor`, 54 patches) |
| :--- | :--- |
| FIFO Queue Coordination | **PASS** (queued cleanly behind sibling job, acquired `threads-x0r-wave2-f52951fcb2`, released `PASSED`) |
| Streamed Install (`adb install -r`) | **PASS** (`Success`, standard unprivileged user install) |
| On-Device ART `dex2oat` (`cmd package compile -m verify -f`) | **PASS** (`Success`) |
| Cold Launch & Deep Link `zaxor-threads://settings` | **PASS** (PID `22741`, 100% Vietnamese `Threads X0R` overview rendered cleanly) |
| Force-Stop & Relaunch Persistence | **PASS** (PID `24776`, Vietnamese UI intact) |
| Full-Session Logcat Audit | **PASS** (`fatal=0`, `verify_err=0`, `anr=0`, `226` extension/lifecycle log lines) |
| User's Existing `com.instagram.barcelona` Protection | **PASS** (`user_threads_untouched: true` — verified identical before & after) |
