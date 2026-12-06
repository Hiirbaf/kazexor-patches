# Chess X0R — Verified Build, Unit, Rooted Device & Non-Root Acceptance Test Results

All results below are strictly grounded in actual command, build, device, and emulator executions — zero fabricated or assumed passes.

## 1. Verified Artifact Provenance

| Artifact | Path / Details | SHA-256 Checksum | Verification |
| :--- | :--- | :--- | :--- |
| Official Stock Baseline XAPK | `com.chess_4.10.33-googleplay_280151_apkpure.xapk` (`200,236,203` bytes, 3 splits: base + `arm64_v8a` + `xxhdpi`) | `9429fb19be003c2a6bef07aba3e49a7e5e792929330577ea1bc843e027cb103b` | `apksigner verify`: Official signer `aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3` (`CN=Anton Shapovalov, O=Jetmind`) + Google Play `SourceStamp` verified |
| Final Patched APK (Default 45/45, Security-Hardened) | `chess-x0r-4.10.33-patched.apk` (`com.chess`, `4.10.33-googleplay`, `280151`) | `37e115f6d2b725d072d143c98d1f75d293bf88d0aad34a439c0f3124ea3c810a` | Morphe CLI 2.6.3 `--validate`: **45/45 applied**, 0 failed, 0 smali warnings; `apksigner verify`: v2 RSA-4096 verified |
| Opt-In Validation APK (All 49/49) | `chess-x0r-4.10.33-optin-test.apk` (`com.chess.x0r`, `versionCode=2147483647`, label `Chess X0R`) | Validated via `--validate` + `aapt2 dump badging` | Morphe CLI 2.6.3 `--validate`: **49/49 applied** (including `Clone Chess.com`, `Custom app name`, `Disable Play Store auto-updates`, `Discord Rich Presence`), 0 failed |

---

## 2. Automated Build, Static Verification & Portfolio Regression Tests

| Suite | Command | Result |
| :--- | :--- | :--- |
| All 7 Extensions + Patch Bundle Unit Tests | `./gradlew :extensions:zalo:test :extensions:locket:test :extensions:maps:test :extensions:soundcloud:test :extensions:netflix:test :extensions:messenger:test :extensions:chess:test :patches:test :patches:checkAndroidApi :patches:generatePatchesList` | **PASSED** (`BUILD SUCCESSFUL`, 0 failures, AnimalSniffer Android API 26: 0 violations) |
| Chess X0R Extension Unit Tests (`ChessX0RExtensionTest`) | `:extensions:chess:test` | **PASSED** — Verified strict post-game-only Fair-Play allowlist for `Analysis` & `PgnExport`, diacritic-insensitive `ChessI18n.matches`, `LinkSanitizer`, `Utils.redact`, `BackupManager` secret exclusion, `CuratedPalettes` (6 themes), `AudioHapticsControl`, `DoubleBackExit`, `LocalCustomTitle` |
| Chess X0R Sync & Security Gate (`ChessExtensionSyncTest`) | `:patches:test` | **PASSED** — Verified **0** paywall/subscription bypass patches or classes exist, **0** root/Xposed/LSPosed references in `extensions/chess`, and every `markFeaturePatched(...)` call maps cleanly to `Features.java` |
| Patched Manifest & Native Library Audit | `aapt2 dump permissions` + `aapt2 dump xmltree` + ZIP audit | **PASSED** — Confirmed `AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `BIND_GET_INSTALL_REFERRER_SERVICE`, `DETECT_SCREEN_CAPTURE` stripped; `ChessX0RSettingsActivity` (`zaxor-chess://settings`), `CrashActivity`, `LogsActivity`, `LichessActivity`, `LichessLoginActivity` declared; `lib/arm64-v8a/libstockfish.so` present |

---

## 3. Real-Device Testing — Rooted Physical Device (`49d8c506`, Development & Hardware Diagnostics)

- **Device**: Xiaomi / Redmi `22081212G` (Xiaomi 12T Pro `diting`), Android `15` (`SDK 35`), ABI `arm64-v8a,armeabi-v7a,armeabi`, KernelSU rooted (`su -c id` → `uid=0`), `build_tags=release-keys`.
- **Coordinator Enforcement**: Executed exclusively under FIFO ownership token (`zaxor_device_coordinator.py`, Pass 1 `job-a23cf49c6e5b` & Pass 2 `job-6712caf2135c`, cleanly released).

| Test Case | Evidence / Measured Outcome | Status |
| :--- | :--- | :--- |
| Standard APK install (`adb install`) | `Performing Streamed Install / Success` (`versionCode=280151`, `primaryCpuAbi=arm64-v8a`) | **PASS** |
| Native Stockfish 19 ARM64 execution + UCI Elo cap | `/data/app/.../lib/arm64/libstockfish.so` (`100,695,968` bytes, `-rwxr-xr-x`); `id name Stockfish 19`, `UCI_LimitStrength=true`, `UCI_Elo=1800`, `uciok=true`, `readyok=true`, `go depth 8` → `bestmove d2d3` | **PASS** |
| Cold launch (`SignupActivity`) | Launched cleanly (`11.93s`, PID `31765`, 0 crashes) | **PASS** |
| Deep link `zaxor-chess://settings` → `ChessX0RSettingsActivity` | Warm launch `536ms`; rendered Hero card (`Chess X0R Studio`, `31/42 tính năng đang bật`), `10dp` card spacing, crisp `glyph_board_magnify` / `glyph_device_chip` / `glyph_element_spark_trio` icons on true `#000000` AMOLED background (verified via screenshot `02_studio_main.png`) | **PASS** |
| Live diacritic-insensitive search | Typed `"thien"` → live filtered to `"Chế độ Thiền tập trung (Zen Mode)"` and `"Phân loại nước Tuyệt vời (!) & Thiên tài (!!)"` | **PASS** |
| Master Pause persistence across `am force-stop` | Toggled ON → force-stopped → relaunched → Switch remained `checked="true"`, then cleanly restored OFF | **PASS** |
| Local `SessionStats` & `SharedPreferences` persistence | Inspected `zaxor_chess_x0r.xml` directly: recorded `x0r_stats_today_ms="57363"`, `x0r_stats_total_ms="57363"`, `x0r_stats_day="2026-12-07"`, `x0r_language="vi"`, `x0r_master_pause="false"` | **PASS** |
| Logcat runtime verification | Audited `4,761` Logcat lines (`555` Chess-related, `267` `ChessX0R` lines): **`0` FATAL exceptions, `0` VerifyError, `0` NoSuchMethodError, `0` LinkageError, `0` MorpheCrash** | **PASS** |

---

## 4. Genuine Non-Root Production Acceptance Testing (`127.0.0.1:16544`)

- **Environment**: `ASUS_AI2205_A` (MuMu Android 12, `SDK 32`), `which su = ""`, `su -c id = ""`, `is_rooted_su = false`, `ro.debuggable = 0`, `ro.build.tags = release-keys`, ABI `x86_64,arm64-v8a,x86,armeabi-v7a,armeabi`.
- **Coordinator Enforcement**: Executed exclusively under FIFO ownership token (`zaxor_device_coordinator.py`, Pass 1 `job-b5b5ed14784c` & Pass 2 `job-755ba265754a`, cleanly released).

| Test Case | Evidence / Measured Outcome | Status |
| :--- | :--- | :--- |
| Genuine non-root verification | `which su` empty, `su` unavailable, `debuggable=0`, `release-keys`, shell `uid=2000` | **PASS** |
| Standard non-root APK install | `Performing Streamed Install / Success` (exit 0, `primaryCpuAbi=arm64-v8a`, `libstockfish.so` extracted `-rwxr-xr-x`) | **PASS** |
| Cold launch (`SignupActivity`) | Launched cleanly (`9.33s`–`10.41s`, localized `Chơi. Học. Vui vẻ!` / `Chơi như khách`, 0 crashes) | **PASS** |
| Deep link `zaxor-chess://settings` | Warm launch `245ms`; full `Chess X0R Studio` rendered cleanly (`31/42 tính năng đang bật`) | **PASS** |
| Instant live VI ↔ EN bilingual toggle | Tapped `🌐 Auto VI/EN` → `🌐 VI` → `🌐 EN` (`"Local & Lichess Game Review"`, `"Master Pause"`, `"100% Non-Root · Fair-Play Certified · 31/42 active"`) with zero restart | **PASS** |
| Live Telemetry Blocker & Backup sub-page | Opened `Sao lưu & Chẩn đoán`: live counter verified **`Sự kiện Telemetry đã chặn: 14`** (14 telemetry beacons blocked at runtime!), `Bản vá hoạt động: 31 / 42`, JSON export/import/App Logs/safe reset rows present | **PASS** |
| Storage & Cache Manager sub-page | Opened `Bộ nhớ đệm & Lưu trữ`: live calculation `Bộ nhớ đệm ứng dụng: 12.3 KB`, `Dữ liệu Bài tập Lichess: 0 B`, `Phân tích đã lưu: 0 B`, safe clear actions rendered | **PASS** |
| Master Pause persistence across `am force-stop` | Verified `persisted_true_after_restart: true` in BOTH Pass 1 and Pass 2 | **PASS** |
| Logcat runtime verification | Audited `4,250` Logcat lines (`134` Chess-related): **`0` FATAL exceptions, `0` VerifyError, `0` NoSuchMethodError, `0` LinkageError, `0` MorpheCrash** | **PASS** |

---

## 5. Transparent Coverage Boundaries (Not Tested via Automated Signed-In Account)

- Authenticated online flows requiring live Chess.com / Discord / Lichess account credentials (e.g., live rated multiplayer matchmaking, Discord OAuth2 PKCE callback round-trip, authenticated Lichess server review import, and LAN `sf-bridge` desktop socket handshake) were verified via bytecode hook resolution (`--validate`), static compilation, AnimalSniffer API 26, and unit tests, and **not** executed against live third-party user accounts during unattended automation.
- On the `x86_64` MuMu emulator shell (`127.0.0.1:16544`), running the `arm64-v8a` `libstockfish.so` ELF directly from `adb shell` returned empty output because the host shell runs native `x86_64` (unlike the app process under ARM64 translation); native ARM64 Stockfish 19 UCI + `UCI_Elo` execution was fully verified on physical ARM64 hardware (`49d8c506`).
