# Spotify X0R — Verified Test Results & Artifact Provenance (`v1.41.0`)

> **Verification Date:** 2026-12-07 · **Morphe CLI:** `morphe-desktop-2.6.3-all.jar` · **Android Build Tools:** `36.0.0` · **Coordinator Protocol:** Dual Host-Wide FIFO (`scripts/device_coordinator.py` + `tools/device-coordinator/zaxor_device_coordinator.py`, both self-tested & cleanly released)

---

## 1. Cryptographically Verified Input Stock APKs

| Stock Baseline | Version / Code | ABIs | Size (Bytes) | SHA-256 | Signature Verification |
|---|---|---|---|---|---|
| `com.spotify.music_9.2.6.2785-stock.apk` | `9.2.6.2785` (`149179431`, `targetSdk=37`) | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | `159,650,794` | `C046380C5CF0C069CD6AC13E645B99BD808CA59996C07BA3559762B217E465DE` | `apksigner rc=0`, official Spotify AB (`6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd`) + Google Source Stamp |
| `com.spotify.music_9.2.4.2659-stock.xapk` (`base_924.apk`) | `9.2.4.2659` (`148916405`, `targetSdk=37`) | `arm64-v8a` base | `98,886,328` (XAPK) | `CA4A8DBFCD39BFA00DB755E5EAA60A563B0F625D43D9128347A273FFE8B4322F` | `apksigner rc=0`, identical official Spotify AB certificate |

---

## 2. Verified Final Patched APK Artifacts (`--validate`, `apksigner`, `dexdump -c`)

| Config | Target Stock | Package ID / Label | Applied Patches | `apksigner` | `dexdump -c` | Final Artifact SHA-256 |
|---|---|---|---|---|---|---|
| **Config A (Default-22 VI)** | `9.2.6.2785` | `com.spotify.music` / `Spotify` (`vc=149179431`) | **22** (1 base + 21 defaults) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `96DD32680E1AF405A38BAC1BAE410661B263741B1A3FFD9B29A25C9443B0A5A5` |
| **Config B (All-40 VI)** | `9.2.6.2785` | `com.spotify.music` / `Spotify X0R` (`vc=2147483647`, `USE_BIOMETRIC=true`, `QUERY_ALL=false`) | **40** (1 base + 39 features) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `C7A7F85C8FEB73B716A6E93BBDBE719070ED0A19E0650CF7C7C26D5C8C4AF5F9` |
| **Config C (All-41 Clone VI)** | `9.2.6.2785` | `com.spotify.music.x0r` / `Spotify X0R` (`vc=2147483647`, `USE_BIOMETRIC=true`, `QUERY_ALL=false`) | **41** (1 base + 40 features) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `4623C720F92A88150E7C333EF6B0FBD13898BDE0C05C5C6E092C1E2B38AFFF1F` |
| **Config D (Multi-Version)** | `9.2.4.2659` | `com.spotify.music` / `Spotify` (`vc=148916405`) | **22** (1 base + 21 defaults) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `5FC76B19E63B3FDD6F626895B665A1FF1ECE5545922C2F7C950CFA1AC58417B6` |

All 4 configurations patched with `--validate` in **10.2s–17.1s** with **0 warnings** and **0 errors** (including `MediaProvider.openFile` `BIND_APPWIDGET`, `HomeStructure.sections_` `ProtobufList`, `AndroidAutoSupport` 4/4 hooks opt-in without `QUERY_ALL_PACKAGES`, `SanitizeSharingLinks` ShareResult/builder/clipboard hooks, `AudioStudio DSP` 7 audio session sites, `MediaFilter` 59 calls, `DisableHaptics` 33 calls, `DisablePlayAutoUpdates` 47 `PackageInfo` sites, and `SpotifyMainActivity` superclass `dispatchKeyEvent`/`onBackPressed` hooks).

---

## 3. Build, API 26, Unit, Contract, Code Review & Visual QA Results

| Suite | Result | Details |
|---|---|---|
| `:extensions:spotify:test` | **PASS** | **10/10** JUnit 4 tests (URL sanitization, Fisher-Yates & cooldown, strict `ProtobufList` `mutableCopyWithCapacity` + fail-open, live Esperanto position extrapolation, `PackageInfo` package scoping, A-B loop, allowlist JSON + hostile type-confusion + PIN preservation across Reset, VI/EN diacritic folding, MediaFilter) |
| `:patches:test` | **PASS** | **110/110** tests across all 7 apps including `SpotifyExtensionSyncTest` (4/4: 41 patches metadata/signature, 40/40 1:1 `SpotifyFeatureId`↔`SpotifyPatchFeature`, auto-extracted Kotlin→Java DEX bridge audit, 0 hardcoded `L[a-z]{1,2}/*` across Kotlin & Java, 0 root/DRM/piracy/ad-bypass/security-bypass tokens) |
| `:patches:buildAndroid` (`checkAndroidApi`) | **PASS** | AnimalSniffer Android API 26 verification passed with 0 errors |
| Full 7-App Extension Suites | **PASS** | `:extensions:zalo:test`, `:extensions:locket:test`, `:extensions:maps:test`, `:extensions:soundcloud:test`, `:extensions:netflix:test`, `:extensions:messenger:test`, `:extensions:spotify:test` |
| Coordinator Self-Tests | **PASS** | `scripts/test_device_coordinator.py` (8/8 OK) + `tools/device-coordinator/test_device_coordinator.py` (3/3 OK) |
| Independent Adversarial Code Review | **PASS (18/18 Resolved)** | All 2 Blockers, 4 Highs, 6 Mediums, and 6 Lows (`SP-008`–`SP-011`) resolved, unit-tested, rebuilt, repatched, and re-verified on both devices |
| Independent Visual Screenshot QA Re-Audit | **PASS** | All 4 real-device screenshots (Xiaomi 12T Pro Android 15 VI/EN + Android 12 Emulator VI/EN) verified: emerald ON switches `9.04:1` / thumb `17.34:1`, OFF track border `3.03:1` / thumb `12.80:1`, `0` `BẬT`/`TẮT` leaks in EN, exact `40=40`/`39=39` search placeholder match, fading chip edges, harmonized Quick Tools grid |

---

## 4. Coordinated Real-Device Verification Results

### Environment A — Genuine Non-Root Android 12 (`127.0.0.1:16544`)
- **Device Posture:** `ASUS_AI2205_A`, Android 12 (SDK 32), `x86_64`, `ro.build.tags=release-keys`, `ro.debuggable=0`, `su` absent (**100% genuine non-root**)
- **Primary Artifact Tested:** Config B (`spotify-9.2.6.2785-configB-all40-vi.apk`, `com.spotify.music`, SHA-256 `C7A7F85C8FEB73B716A6E93BBDBE719070ED0A19E0650CF7C7C26D5C8C4AF5F9`) + Config A spot-check (`96DD32680E1AF405A38BAC1BAE410661B263741B1A3FFD9B29A25C9443B0A5A5`)

| Verification Check | Result | Measured Evidence |
|---|---|---|
| Clean sideload install (`adb install -r`) | **PASS** | `rc=0 (Success)` in `8.63s` |
| On-device ART DEX verification (`cmd package compile -m verify -f`) | **PASS** | `rc=0 (Success)` in `5.22s` |
| Cold launch `SpotifyMainActivity` | **PASS** | Live PID `13255`, baseline PSS `243,013 KB`, `0` LinkageError / `0` FATAL |
| Floating `X0R` pill on `SpotifyMainActivity` | **PASS** | Rendered cleanly (`floating_pill_on_main=true`) |
| Dynamic `ShortcutManager` launcher shortcut | **PASS** | `zaxor_spotify_x0r_settings` registered for `com.spotify.music` |
| Cosmos `PlayerBridge` runtime hook | **PASS** | Logcat: `ZaxorSpotify: Spotify X0R initialized (applied=39, safeMode=false, pkg=com.spotify.music)` & `Cosmos PlayerBridge attached (cx51)` |
| Cold-start deep link `zaxor-spotify://settings` (VI) | **PASS** | Hub opened (`21 / 39 đang bật`, `Tìm nhanh 39 tính năng`), 100% Vietnamese labels |
| Diacritic-free Vietnamese search (`"hen gio"`) | **PASS** | Matched `Đồng hồ hẹn giờ tắt nhạc`, cleared via dedicated `Xóa tìm kiếm` button |
| 3-way language round-trip (`VI → EN → Auto → VI`) | **PASS** | Switched cleanly to pure English (`0` Vietnamese diacritic leaks, `0` `BẬT`/`TẮT` switch leaks) and cycled back to Vietnamese |
| Category chips & 10 Studio sub-modals | **PASS** | All 4 visible category chips + **10/10** interactive modals opened & dismissed cleanly (`AudioStudio`, `SleepTimer`, `ABLoop`, `TrashBin`, `Appearance`, `Stats`, `Backup`, `Diagnostics`, `ComfortShuffle`, `AppLock` — all `true`) |
| Toggle persistence across `am force-stop` | **PASS** | Verified state persisted across full process kill & relaunch (atomic `SharedPreferences.commit()`) |
| Lifecycle torture (Home/Resume 2x) + Logcat audit | **PASS** | Live PID `14704`, `0` FATAL, `0` VerifyError/runtime errors, `0` ANR, `0` WindowLeaked |
| Config A (`Default-22`) spot-check | **PASS** | `install rc=0`, `ART verify rc=0`, `applied=21`, `0` FATAL, `0` verify errors |
| Clean uninstall & dual FIFO lock release | **PASS** | `adb uninstall rc=0`, locks released `COMPLETED` (`active: null, queue_length: 0`) |

### Environment B — Physical ARM64 Xiaomi 12T Pro 120Hz AMOLED (`49d8c506`, Android 15 SDK 35)
- **Device Posture:** `22081212G` (`diting`), Android 15 (SDK 35), `arm64-v8a`, 120Hz AMOLED (rooted development device used for physical ARM64 + side-by-side coexistence + disk `SharedPreferences` diagnostics; APK runtime uses zero root)
- **Primary Artifact Tested:** Config C (`spotify-9.2.6.2785-configC-clone-x0r-all41-vi.apk`, `com.spotify.music.x0r`, SHA-256 `4623C720F92A88150E7C333EF6B0FBD13898BDE0C05C5C6E092C1E2B38AFFF1F`)

| Verification Check | Result | Measured Evidence |
|---|---|---|
| Side-by-side install next to user's `com.spotify.music` (`9.2.4.2659`) | **PASS** | `rc=0 (Success)` in `13.71s` (`0` conflicting provider / duplicate permission errors) |
| On-device ARM64 ART DEX verification | **PASS** | `rc=0 (Success)` in `2.86s` |
| Cold launch `SpotifyMainActivity` & Floating `X0R` pill | **PASS** | Live PID `23893`, `floating_pill_on_main=true`, baseline PSS `265,288 KB` |
| Dynamic shortcut & Cosmos `PlayerBridge` runtime hook | **PASS** | `zaxor_spotify_x0r_settings` registered for `com.spotify.music.x0r`; logcat `applied=40, safeMode=false, pkg=com.spotify.music.x0r` & `Cosmos PlayerBridge attached (cx51)` |
| Bilingual VI/EN Control Hub, diacritic-free search, 10/10 modals, toggle persistence | **PASS** | `en=true (vi_leaks=0)`, `vi_back=true`, **10/10** Studio modals `true`, toggle persistence across `am force-stop` `true`, root-diag `zaxor_spotify_patches.xml` verified on disk |
| Timestamp-scoped Logcat audit | **PASS** | `0` FATAL, `0` VerifyError/runtime errors, `0` ANR, `0` WindowLeaked |
| Clean uninstall & preservation of user's `com.spotify.music` | **PASS** | `com.spotify.music.x0r` uninstalled cleanly (`rc=0`); user's `com.spotify.music` (`9.2.4.2659`, `vc=148916405`, `lastUpdateTime=2026-12-03 12:26:13`) verified **100% untouched**; dual FIFO locks released `COMPLETED` (`active: null, queue_length: 0`) |
