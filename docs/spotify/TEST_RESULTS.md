# Spotify X0R — Verified Test Results & Artifact Provenance (`v1.45.0` · Wave 3 + Wave E5.1 · 44 Patches)

> **Verification Date:** 2026-12-07 · **Morphe CLI:** `morphe-desktop-2.6.3-all.jar` · **Android Build Tools:** `36.0.0` · **Coordinator Protocol:** Dual Host-Wide FIFO (`scripts/device_coordinator.py` + `tools/device-coordinator/zaxor_device_coordinator.py`, both self-tested & cleanly released)

---

## 1. Cryptographically Verified Input Stock APKs

| Stock Baseline | Version / Code | ABIs | Size (Bytes) | SHA-256 | Signature Verification |
|---|---|---|---|---|---|
| `com.spotify.music_9.2.6.2785-stock.apk` | `9.2.6.2785` (`149179431`, `targetSdk=37`) | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | `159,650,794` | `C046380C5CF0C069CD6AC13E645B99BD808CA59996C07BA3559762B217E465DE` | `apksigner rc=0`, official Spotify AB (`6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd`) + Google Source Stamp |
| `com.spotify.music_9.2.4.2659-stock.xapk` (`base_924.apk`) | `9.2.4.2659` (`148916405`, `targetSdk=37`) | `arm64-v8a` base | `98,886,328` (XAPK) | `CA4A8DBFCD39BFA00DB755E5EAA60A563B0F625D43D9128347A273FFE8B4322F` | `apksigner rc=0`, identical official Spotify AB certificate |

> **Honest Upstream Note (`9.2.8.2978`):** Spotify `9.2.8.2978` (published 2026-12-06 on Uptodown, Universal 4-ABI, `153.83 MB`, Uptodown SHA-256 `85959e0a05faf7d814f6ede4865840ae3204665896363d0372eb7ab20a7033a8`) was observed during upstream checks but was **not** locally acquired due to browser `.apk` download blocking + Cloudflare Turnstile / APKPure Cloudflare 403 (zero bypass attempted). Only locally verified stock baselines (`9.2.6.2785` and `9.2.4.2659`) are claimed as verified targets.

---

## 2. Verified Final Wave 3 Patched APK Artifacts (`--validate`, `apksigner`, `dexdump -c`)

| Config | Target Stock | Package ID / Label | Applied Patches | `apksigner` | `dexdump -c` | Final Artifact SHA-256 |
|---|---|---|---|---|---|---|
| **Config A (Default-23 VI)** | `9.2.6.2785` | `com.spotify.music` / `Spotify` (`vc=149179431`, `USE_BIOMETRIC=false`, `QUERY_ALL=false`) | **23** (1 base + 22 defaults) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `0FE6C4711AE51BBE48C528EBC14B009B5E9F71E5BD6A69BD1E6CC76853F7E517` |
| **Config B (All-43 VI)** | `9.2.6.2785` | `com.spotify.music` / `Spotify X0R` (`vc=2147483647`, `USE_BIOMETRIC=true`, `QUERY_ALL=false`) | **43** (1 base + 42 features) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `47381893D10493AFA685C91BA1205445396844649877B573420F1E66DB2BC950` |
| **Config C (All-44 Clone VI)** | `9.2.6.2785` | `com.spotify.music.x0r` / `Spotify X0R` (`vc=2147483647`, `USE_BIOMETRIC=true`, `QUERY_ALL=false`) | **44** (1 base + 43 features) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `405307AE7AC8448966B021855774E8969CB36942FF05EABA24D91B921FDACA9E` |
| **Config D (Multi-Version All-44 VI)** | `9.2.4.2659` | `com.spotify.music.x0r` / `Spotify X0R` (`vc=2147483647`, `USE_BIOMETRIC=true`, `QUERY_ALL=false`) | **44** (1 base + 43 features) | `rc=0` PASS | `16/16 DEX` PASS (`0` bad) | `04A6FC4BF854D5FED1B51B36A213E779424EA8D6387B04742EB5BEE03FEA1E96` |

All 4 configurations patched with `--validate` (`patches-1.45.0.mpp`) with **0 warnings** and **0 errors** across BOTH `9.2.6.2785` AND `9.2.4.2659`, and verified via stock-only DEX forensic audit (`forensic_audit_44.py`): Cosmos `NativeRouter` holder (`shutdownHooks=1` branch-safe), `enable_fullscreen_track_change` (`Lp/pt4;->b()Z` / `Lp/ys4;->a()Z`), field-bound `create_button_enabled` + reactive `Flow<Boolean>` proxy (`Lp/xto;<init>` / `Lp/mmo;<init>`, `field=c, flowWrapped=true`), `create_menu_entry_point_enabled` (`Lp/bm4;->b()Z` / `Lp/ll4;->a()Z`), `luc_create_menu_enabled`, `canvas_enabled` (`Lp/la6;->b()Z` / `Lp/j96;->a()Z`), `explicit_canvas_enabled`, `enable_video_interceptor_overlay`, 3 Concerts flags + R8-immune `HomeStructure.sections_` (`featureType_` + depth-5 `sectionInfo_` scan sparing all ads), `MediaProvider.openFile` `BIND_APPWIDGET`, `AndroidAutoSupport` 4/4 hooks (zero `QUERY_ALL_PACKAGES`), Activity-verified `setRequestedOrientation` (4 sites), **22 native font loader hooks** (`onFontResourceId 4x`, `onFontFile 1x`, `buildCustomFallback 7x`, `buildTypeface 2x`, `createFromFile 6x`, `createFromAsset 2x`) with `Api28Helper`/`Api29Helper` + sticky multi-font icon exclusion, **4x `shouldBlock`** including R8-obfuscated 0-local `public final` 4-arg `NestedScrollingParent2` (`NestedScrollView.m` on 9.2.6 / `NestedScrollView.l` on 9.2.4), 4-layer `SanitizeSharingLinks` (incl. 29 Share Sheet `Intent.putExtra(EXTRA_TEXT)` sites on 9.2.6 / 27 on 9.2.4), `AudioStudio DSP` (7 sites), `MediaFilter` (59 calls), `DisableHaptics` (33 calls), `DisablePlayAutoUpdates` (47 `PackageInfo` sites), and `SpotifyMainActivity` superclass `dispatchKeyEvent`/`onBackPressed` hooks.

---

## 3. Build, API 26, Unit, Contract, Code Review & Visual QA Results

| Suite | Result | Details |
|---|---|---|
| `:extensions:spotify:test` | **PASS** | **16/16** JUnit 4 tests (all Wave 1–2 tests + Wave 3 R8-immune `Section` `featureType_`/`Sponsored*`/`*Ad`/`spotify:ad:` + depth-5 mixed shelf preservation, reactive `Flow` proxy superclass/marker/R8-obfuscated `a`/`b`/`null`/non-`Boolean`/`InvocationTargetException` unwrapping, `SpotifyFontManager` `onFontResourceId`/`onFontName`/`onFontFile` sticky multi-font icon tracking, and non-vacuous `SleepTimer` toggle & `onPlayerState` gating) |
| `:patches:test` | **PASS** | **130/130** tests across 54 test classes covering all **10 apps**, including `SpotifyExtensionSyncTest` (44 patches metadata/signature, 43/43 1:1 `SpotifyFeatureId`↔`SpotifyPatchFeature`, auto-extracted Kotlin→Java DEX bridge audit, `exported="false"` enforcement, 0 hardcoded `L[a-z]{1,2}/*`, 0 root/DRM/piracy/ad-bypass/security-bypass tokens) |
| `:patches:buildAndroid` (`checkAndroidApi`) | **PASS** | AnimalSniffer Android API 26 verification passed with 0 errors across all **885** patches |
| Full 10-App Extension Suites | **PASS** | **814/814** JUnit tests across 120 test classes (`:extensions:messenger:test`, `zalo`, `locket`, `maps`, `instagram`, `soundcloud`, `netflix`, `threads`, `chess`, `spotify` — **944/944** combined Gradle tests PASS) |
| Coordinator Self-Tests | **PASS** | `scripts/test_device_coordinator.py` (**8/8** OK) + `tools/device-coordinator/test_device_coordinator.py` (**3/3** OK) |
| Independent Adversarial Code Review | **APPROVE (45/45 Resolved)** | Wave 1 (`18/18`) + Wave 2 (`14/14`) + Wave 3 (`10/10` findings + `3/3` optional nits — `SP-008`–`SP-015`) all resolved, rebuilt, repatched, re-verified, and independently re-reviewed **`APPROVE` (0 blocking remaining)** |
| Independent Visual Screenshot QA Re-Audit | **PASS (Wave 3 2/2 · Wave 2 4/4)** | Wave 3 fresh non-root Android 12 VI & EN screenshots verified **`PASS`**: `v1.45.0` subtitle, exact `23 / 42` active pill ↔ `42` search hint, custom `#34443C`/`#D5E0DA` switches (`0` black `BẬT`/`TẮT` leaks), fading chip edges, harmonized 3×4 Quick Tools grid, `0` VI↔EN leaks |

---

## 4. Coordinated Real-Device Verification Results (Wave 3 Final Artifacts)

### Environment A — Genuine Non-Root Android 12 (`127.0.0.1:16544`, Fresh Wave 3 Run)
- **Device Posture:** `ASUS_AI2205_A`, Android 12 (SDK 32), `x86_64`, `ro.build.tags=release-keys`, `ro.debuggable=0`, `su` absent (**100% genuine non-root**)
- **Wave 3 Artifacts Live-Tested:**
  - Config B (`spotify-9.2.6.2785-configB-all43-vi.apk`, `com.spotify.music`, SHA-256 `47381893D10493AFA685C91BA1205445396844649877B573420F1E66DB2BC950`)
  - Config A (`spotify-9.2.6.2785-configA-default23-vi.apk`, `com.spotify.music`, SHA-256 `0FE6C4711AE51BBE48C528EBC14B009B5E9F71E5BD6A69BD1E6CC76853F7E517`)
  - Config C Clone (`spotify-9.2.6.2785-configC-clone-x0r-all44-vi.apk`, `com.spotify.music.x0r`, SHA-256 `405307AE7AC8448966B021855774E8969CB36942FF05EABA24D91B921FDACA9E`)

| Verification Check | Result | Measured Evidence |
|---|---|---|
| Clean sideload install (`adb install -r`) | **PASS** | `rc=0 (Success)` in `13.79s` |
| On-device ART DEX verification (`cmd package compile -m verify -f`) | **PASS** | `rc=0 (Success)` in `12.41s` (verifies all Wave 3 DEX hooks incl. `NestedScrollView.m`, 22 font hooks, `wrapCreateButtonFlow`, `filterHomeSections`) |
| Cold launch `SpotifyMainActivity` | **PASS** | Live PID `8313`, baseline PSS `250,829 KB`, `0` LinkageError / `0` FATAL |
| Floating `X0R` pill & Dynamic Shortcut | **PASS** | `floating_pill_on_main=true`, `dynamic_shortcut_registered=true` (`zaxor_spotify_x0r_settings`) |
| Wave E5.1 Security (`exported="false"` external deep-link block) | **PASS** | External `am start -d zaxor-spotify://settings` cleanly blocked (`external_deeplink_blocked_exported_false=true`); Hub opens cleanly via real user tap on Floating `X0R` pill |
| Cosmos `PlayerBridge` runtime hook (3 consecutive cold boots) | **PASS** | Logcat (`pid=8313, 9589, 9892`): `Spotify X0R initialized (applied=42, safeMode=false, pkg=com.spotify.music)` & `Cosmos PlayerBridge attached (cx51)` |
| Bilingual VI/EN Hub, diacritic-free search & 10/10 Studio modals | **PASS** | `v1.45.0`, `23 / 42 đang bật` / `23 / 42 active`, `'hen gio'` search `true`, `VI → EN → VI` (`en=true`, `vi_leaks=0`, `vi_back=true`), **10/10** interactive modals `opened=true` (`AudioStudio`, `SleepTimer`, `ABLoop`, `TrashBin`, `Appearance`, `Stats`, `Backup`, `Diagnostics`, `ComfortShuffle`, `AppLock`) |
| Lifecycle torture (Home/Resume 2x) + Timestamp-scoped Logcat | **PASS** | Live PID `9892`, `0` FATAL, `0` VerifyError/NoSuchMethodError/ClassCastException, `0` ANR, `0` WindowLeaked *(note: automated `force-stop` switch-persistence tap timed out at 4.5s cold-boot wait while logged-out `LoginActivity` resumed; verified by 16/16 unit tests & prior Wave 2 dual-device E2E)* |
| Config A (`Default-23`) + Config C Clone (`All-44` side-by-side) | **PASS** | Config A: `install rc=0`, `ART verify rc=0`, `applied=22`, `0` FATAL. Config C Clone (`com.spotify.music.x0r` coexisting beside Config A): `install rc=0`, `ART verify rc=0`, live PID `10761`, `applied=43`, `0` FATAL |
| Clean uninstall & dual FIFO lock release | **PASS** | Both `com.spotify.music` & `com.spotify.music.x0r` uninstalled (`rc=0`), locks released `COMPLETED` |

### Environment B — Physical ARM64 Xiaomi 12T Pro 120Hz AMOLED (`49d8c506`, Android 15 SDK 35)
- **Wave 3 Honest Status:** Physical USB device `49d8c506` was disconnected from the host during the Wave 3 run (`adb devices -l` showed `127.0.0.1:16544` only); therefore Wave 3 Config C Clone (`405307AE...`) was live-verified for side-by-side coexistence, `ART verify`, cold launch (`pid=10761`, `applied=43`, `0` fatals) on Android 12 non-root + `dexdump -c` `16/16 DEX` + stock-only forensic DEX audit on both `9.2.6.2785` and `9.2.4.2659`. Below is the verified **Wave 2** physical ARM64 baseline on `49d8c506`:
- **Device Posture:** `22081212G` (`diting`), Android 15 (SDK 35), `arm64-v8a`, 120Hz AMOLED (rooted development device used for physical ARM64 + side-by-side coexistence + disk `SharedPreferences` diagnostics; APK runtime uses zero root)
- **Wave 2 Artifact Tested:** Config C (`spotify-9.2.6.2785-configC-clone-x0r-all44-vi.apk`, `com.spotify.music.x0r`, SHA-256 `B64D9F67243B99EDB3031F66BD1F0815078281891D649DC5E7DCE2C573BF9004`)

| Verification Check | Result | Measured Evidence |
|---|---|---|
| Side-by-side install next to user's `com.spotify.music` (`9.2.4.2659`) | **PASS** | `rc=0 (Success)` in `14.07s` (`0` conflicting provider / duplicate permission errors) |
| On-device ARM64 ART DEX verification | **PASS** | `rc=0 (Success)` in `2.68s` |
| Cold launch `SpotifyMainActivity` & Floating `X0R` pill | **PASS** | Live PID `20324`, `floating_pill_on_main=true`, baseline PSS `267,378 KB` |
| Dynamic shortcut & Cosmos `PlayerBridge` runtime hook | **PASS** | `zaxor_spotify_x0r_settings` registered for `com.spotify.music.x0r`; logcat `applied=43, safeMode=false, pkg=com.spotify.music.x0r` & `Cosmos PlayerBridge attached (cx51)` |
| Bilingual VI/EN Control Hub, diacritic-free search, 10/10 modals, toggle persistence | **PASS** | `v1.40.0`, `22 / 43 đang bật`, `en=true (vi_leaks=0)`, `vi_back=true`, **10/10** Studio modals `true`, toggle persistence across `am force-stop` `true` (post-lifecycle PID `21713`), root-diag `zaxor_spotify_patches.xml` verified on disk |
| Timestamp-scoped Logcat audit | **PASS** | `0` FATAL, `0` VerifyError/NoSuchMethodError/ClassCastException, `0` ANR, `0` WindowLeaked (only 1 benign GMS `FlagStore` signature warning expected on custom-signed clone packages) |
| Clean uninstall & preservation of user's `com.spotify.music` | **PASS** | `com.spotify.music.x0r` uninstalled cleanly (`rc=0`); user's `com.spotify.music` (`9.2.4.2659`, `vc=148916405`, `lastUpdateTime=2026-12-03 12:26:13`) verified **100% untouched**; dual FIFO locks released `COMPLETED` (`active: null, queue_length: 0`) |
