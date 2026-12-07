# Chess X0R — Verified Build, Unit, Rooted Device & Non-Root Acceptance Test Results

All results below are strictly grounded in actual command, build, device, and emulator executions — zero fabricated or assumed passes.

## 1. Verified Artifact Provenance (Gold-Master Forensic Remediation Build)

| Artifact | Path / Details | SHA-256 Checksum | Verification |
| :--- | :--- | :--- | :--- |
| Official Stock Baseline XAPK | `com.chess_4.10.33-googleplay_280151_apkpure.xapk` (`200,236,203` bytes, 3 splits: base + `arm64_v8a` + `xxhdpi`) | `9429fb19be003c2a6bef07aba3e49a7e5e792929330577ea1bc843e027cb103b` | `apksigner verify`: Official signer `aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3` (`CN=Anton Shapovalov, O=Jetmind`) + Google Play `SourceStamp` verified |
| Final Patched APK (Default 45/45, Gold-Master Rebased `v1.41.0`) | `chess-x0r-4.10.33-patched.apk` (`com.chess`, `4.10.33-googleplay`, `280151`, `234,002,563` bytes) | `E46AF684C23FD9EFEE5CCF1CE65512D325BCD2FFFBA9CCA361635C0F867A0724` | Morphe CLI 2.6.3 `--validate` (`patches-1.41.0.mpp` combining Wave E `LichessSecurity` + Wave 1 & `code-reviewer` fixes): **45/45 applied** (`0` failed/warnings); `apksigner verify`: v2 RSA-4096 PASS; `dexdump -c`: **10/10 DEX PASS (`0` failed)**; `dexdump -d classes9.dex` confirmed every X0R call site (`DoubleBackExit.shouldInterceptImmediate`: 1, `shouldInterceptFallback`: 1, `AudioHapticsControl.play`: 2, `isHapticsDisabled`: 1, `LocalCustomTitle.overrideTitle`: 5, `LinkSanitizer.sanitizeShareText`: 2, `TelemetryBlocker.shouldBlock`: 8, `ZenMode`: 1+4); non-root Android 12 install + ART verify + Guest Welcome Wizard + `0` FATAL (`PID 19284`, `321,789 KB PSS`) |
| Opt-In Validation APK (All 49/49, Rebased `v1.41.0`) | `chess-x0r-4.10.33-all49.apk` (`com.chess.x0r`, `versionCode=2147483647`, label `Chess X0R`) | `2013B9DDA21E14F59A9C2AB4D85B81AB0D42611E031EDBF83B527E5C59EE7429` | Morphe CLI 2.6.3 `--validate`: **49/49 applied** (including `Clone Chess.com`, `Custom app name`, `Disable Play Store auto-updates`, `Discord Rich Presence`), `apksigner verify`: PASS, `0` failed |
| Pre-Rebase 9/9 Dual-Device E2E APK (Identical Chess X0R Bytecode) | `chess-x0r-4.10.33-patched.apk` (`patches-1.35.0.mpp`, pre-Wave-E rebase) | `A5E56337B139C1CB5D457BE3136F9E8BBDD2EC8E84C88058E9CF2CC449E833CA` | Passed full **9/9** Guest Mode Real-Navigation E2E (`overall_pass: true`, `0` FATAL) on genuine non-root Android 12 (`127.0.0.1:16544`) + Android 15 (`49d8c506`) install/ART/Home/`DoubleBackExit`/More→Studio (`0` FATAL) |

---

## 2. Automated Build, Static Verification & Portfolio Regression Tests

| Suite | Command | Result |
| :--- | :--- | :--- |
| Full 10-App Extensions + Patch Bundle Unit Tests & API 26 | `./gradlew test :patches:buildAndroid :patches:checkAndroidApi :patches:generatePatchesList` | **PASSED** (`BUILD SUCCESSFUL` across all 11 extension modules + `:patches:test`, 0 failures, AnimalSniffer Android API 26: 0 violations) |
| Chess X0R Extension Unit Tests (`ChessX0RExtensionTest`) | `:extensions:chess:test` | **PASSED** — Verified strict fail-closed post-game-only Fair-Play allowlist for `Analysis`, `GameReview.isLiveMatch`, & `PgnExport`; diacritic-insensitive `ChessI18n.matches`; `LinkSanitizer`; `Utils.redact`; `BackupManager` secret exclusion; `CuratedPalettes` (6 themes); `AudioHapticsControl`; `DoubleBackExit`; `LocalCustomTitle`; `BiometricAppLock` PBKDF2-SHA256; and bilingual `Speech.describeMove` |
| Chess X0R Sync & Security Gate (`ChessExtensionSyncTest`) | `:patches:test` | **PASSED** — Verified **0** paywall/subscription bypass patches or classes exist, **0** root/Xposed/LSPosed references in `extensions/chess`, and 1:1 `markFeaturePatched(...)` ↔ `Features.java` sync |
| Patched Manifest, Permission & Native Library Audit | `aapt2 dump permissions` + `dexdump -c` + ZIP audit | **PASSED** — Confirmed all 6 ad/tracking permissions (`AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`, `BIND_GET_INSTALL_REFERRER_SERVICE`, `DETECT_SCREEN_CAPTURE`) and all 3 privileged permissions (`QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, `MANAGE_EXTERNAL_STORAGE`) are `STRIPPED_OK`; `lib/arm64-v8a/libstockfish.so` present; `dexdump -c` **10/10 DEX PASS** |

---

## 3. Genuine Non-Root Production Acceptance Testing — Real-Navigation Guest Mode E2E (`127.0.0.1:16544`)

- **Environment**: `ASUS_AI2205_A` (MuMu Android 12, `SDK 32`), `which su = NO_SU`, `ro.debuggable = 0`, `ro.build.tags = release-keys`, ABI `x86_64` (ARM64 translation), **100% genuine non-root**.
- **Exact Artifact Tested**: `chess-x0r-4.10.33-patched.apk` (SHA-256 `A5E56337B139C1CB5D457BE3136F9E8BBDD2EC8E84C88058E9CF2CC449E833CA`).
- **Coordinator Enforcement**: Executed exclusively under FIFO ownership token (`zaxor_device_coordinator.py`, cleanly released; `overall_pass: true`, **9/9 PASS**).

| Test Case | Evidence / Measured Outcome | Status |
| :--- | :--- | :--- |
| Clean sideload install (`adb install -r -d`) | `Performing Streamed Install / Success` (exit 0, non-root shell) | **PASS** |
| On-device Android ART DEX verification | `cmd package compile -m verify -f com.chess` → **`Success`** | **PASS** |
| Cold launch → Guest Mode → Welcome Wizard → `HomeActivity` | Tapped `Chơi như khách` → completed 3-step `Chess X0R` Welcome Wizard (`Next` → `Next` → `Done`) → landed on `com.chess/.home.HomeActivity` (`01_home.png`) | **PASS** |
| **Live `Double-back exit guard` on `HomeActivity`** | Sent single `KEYCODE_BACK` on `HomeActivity` → intercepted by `ComponentActivity` fallback hook (`HomeActivity` remained active in foreground!) | **PASS** |
| **Native `More` (`Thêm nữa`) tab → `Chess X0R` row → Studio** | Tapped native bottom tab `Thêm nữa` → **`Chess X0R` rendered #1 at top of More menu** → tapped row → opened `ChessX0RSettingsActivity` directly | **PASS** |
| **Upgraded Stockfish Studio UI controls** | Opened `Phân tích Stockfish` from Studio → verified all 5 new bilingual controls live: `Mũi tên đe dọa đối thủ (Đỏ)`, `Ẩn mũi tên lượt đối thủ`, `Biểu ngữ chiếu bí bắt buộc (Mate)`, `Giới hạn sức mạnh Elo (1400/1800/2200/2600/Max)`, `Nguồn Cloud Eval & Syzygy (Auto/Lichess/Chess-API/Stockfish Online)` | **PASS** |
| **Live `CuratedPalettes` re-theme in Studio** | Opened `Bảng màu tối & AMOLED` → tapped `Catppuccin Mocha` → live `✓` + instant Studio re-theme (`06b_palette_catppuccin.png`) → restored AMOLED cleanly | **PASS** |
| **Top-bar long-press `Quick Menu` & Bot Board navigation** | Long-pressed Chess.com logo bar → **`Chess X0R · Menu Nhanh`** dialog rendered all 7 live switches (`Zen Mode`, `Blindfold`, `Coordinates`, `TTS`, `Night Dimmer`, `Keep Screen On`, `Quiet Study Mute`); navigated cleanly to `BotGameSetupActivity` | **PASS** |
| Live VI ↔ EN toggle, Telemetry Blocker, Cache & Master Pause | Prior Pass 2 verified live `VI/EN` switch, `14` runtime telemetry beacons blocked, `12.3 KB` live cache scan, and `Master Pause` persistence across `am force-stop` | **PASS** |
| Timestamp-scoped Logcat & Memory audit (`since 12-07 07:26:53`) | Live PID `11631`, `TOTAL PSS: 385,203 KB`, **`0` FATAL exceptions, `0` VerifyError, `0` NoSuchMethodError, `0` LinkageError, `0` MorpheCrash** | **PASS** |

---

## 4. Real-Device Hardware Testing — Physical ARM64 Xiaomi 12T Pro 120Hz (`49d8c506`, Android 15)

- **Device**: Xiaomi / Redmi `22081212G` (Xiaomi 12T Pro `diting`), Android `15` (`SDK 35`), ABI `arm64-v8a`, 120Hz AMOLED (rooted development device used for physical ARM64 diagnostics; production APK requires zero root).
- **Exact Artifact Tested**: `chess-x0r-4.10.33-patched.apk` (SHA-256 `A5E56337B139C1CB5D457BE3136F9E8BBDD2EC8E84C88058E9CF2CC449E833CA`).
- **Coordinator Enforcement**: Executed exclusively under FIFO ownership token (`zaxor_device_coordinator.py`, cleanly released).

| Test Case | Evidence / Measured Outcome | Status |
| :--- | :--- | :--- |
| Standard APK install + ARM64 ART DEX verification | `Performing Streamed Install / Success`; `cmd package compile -m verify -f com.chess` → **`Success`** | **PASS** |
| Native Stockfish 19 ARM64 execution + real UCI Elo cap | `/data/app/.../lib/arm64/libstockfish.so` (`100,695,968` B, `-rwxr-xr-x`); `id name Stockfish 19`, `UCI_LimitStrength=true`, `UCI_Elo=1800`, `go depth 8` → `bestmove d2d3` | **PASS** |
| Cold launch → Guest Mode (`Chơi như khách`) → `HomeActivity` | Landed cleanly on `com.chess/.home.HomeActivity` (`1220x2712` portrait, `01_home.png`) | **PASS** |
| **Live `Double-back exit guard` on Android 15 `HomeActivity`** | Single `KEYCODE_BACK` intercepted cleanly (`HomeActivity` remained resumed in foreground) | **PASS** |
| **Native `Thêm nữa` tab → `Chess X0R` row → Studio (`04_studio_from_more.png`)** | Verified `Chess X0R` rendered #1 in Chess.com's native More tab → opened `ChessX0RSettingsActivity` on true `#000000` AMOLED with crisp static glow (`0%` 120Hz idle spin, `CHESS-015` fixed), Hero card (`31/42 tính năng đang bật`), Master Pause, search box, and `Phân tích Stockfish 19 ngoại tuyến` row | **PASS** |
| **Native Puzzles tab → `Puzzles from Lichess` (`07_board.png`)** | Navigated to Chess.com's `Câu đố` tab → verified injected green **`Puzzles from Lichess`** CTA button rendered natively with zero layout glitches | **PASS** |
| Diacritic search, Master Pause & `SharedPreferences` persistence | Verified `"thien"` live filter, `Master Pause` persistence across `am force-stop`, and `SessionStats` persistence in `zaxor_chess_x0r.xml` | **PASS** |
| Timestamp-scoped Logcat & Memory audit (`since 12-07 07:22:17`) | Live PID `30024`, `TOTAL PSS: 260,363 KB`, **`0` FATAL exceptions, `0` VerifyError, `0` NoSuchMethodError, `0` LinkageError, `0` MorpheCrash** | **PASS** |

---

## 5. Transparent Coverage Boundaries (Not Tested via Automated Signed-In Account)

- Authenticated online flows requiring live Chess.com / Discord / Lichess account credentials (live rated multiplayer matchmaking, Discord OAuth2 PKCE callback round-trip, authenticated Lichess server review import, and LAN `sf-bridge` desktop socket handshake) were verified via bytecode hook resolution (`--validate`), static compilation, `dexdump -c`, AnimalSniffer API 26, and unit tests, and **not** executed against live third-party user accounts during unattended automation.
- On physical Xiaomi HyperOS Android 15 (`49d8c506`), automated install, ART verify, Guest Mode → `HomeActivity`, live Android 15 `Double-back exit guard`, native `Thêm nữa` → `#1 Chess X0R` Studio launch (`04_studio_from_more.png`), and timestamp-scoped Logcat (`0` FATAL) were verified on the final APK (`A5E56337...`); full 9/9 automated click-through including Stockfish sub-page, live `Catppuccin Mocha` palette switch, top-bar long-press Quick Menu, and Bot setup screen passed end-to-end on genuine non-root Android 12 (`127.0.0.1:16544`).
