# Google Maps (`com.google.android.apps.maps`) — Verification & Test Results

> **Target APK:** `com.google.android.apps.maps` `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`, `arm64-v8a`)  
> **Official Input Verification:** Verified Google LLC signature via `apksigner` (`7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053`)  
> **Final Tested Default APK (68/68 default patches):** `app.zaxor.android.apps.maps`  
> - **SHA-256:** `1581c00e01af70ca163bbc9988e3ccbd09693304bb2aa384748dc9d253bccef2`  
> - **Size:** `105,686,887` bytes  
> **Final Tested Full Opt-In APK (79/79 compatible patches):** `app.zaxor.android.apps.maps.microg`  
> - **SHA-256:** `6794fb90d6e6383b3bd813fbc6387da582dea8c1964e08ae8b1035da25f5b7a2`  
> - **Size:** `106,068,763` bytes

---

## 1. Automated Unit Tests, API Compliance & Coordinator Suite

| Suite | Command | Result | Highlights |
|---|---|---|---|
| **Maps Java Extension JUnit Suite** | `.\gradlew :extensions:maps:test` | **PASS (Exit 0)** | Full Wave 1–3 regression suite covering all Wave 1–2 helpers (`SearchAds`, `MapsCleanShare`, `MapsLiveHud`, `ZaxorMapsPrefs`, `BlitzerMobileCameras`, `MapsBydVehicle`, `VoiceSynthesisRouter`, `MapsShortLinkExpander`, `MapsAudioRouting`, `MapsTtsEnhancement`, `MapsBydMotionSensors`, `MapsEvBatteryIcon`) PLUS all 12 Wave 3 modules (`MapsWindowSecurity` `FLAG_SECURE` bitmask arbitration, `MapsAppLock` fail-closed/timeout/Master-Pause immunity, `MapsPrivacyShield`, `MapsScreenComfort`, `MapsDisplayControl`, `MapsMapUiTweaks`, `MapsDoubleBackExit`, `MapsUpdateGuard`, `MapsInstallerSpoof`, `MapsVirtualLocation` O(1) longitude normalization & metadata stripping, `MapsCoordToolkit` OLC Plus Code `nextDown(180.0)` & DMS, `MapsGpxRecorder` GPX 1.1 XML 1.0 control-char sanitization & NaN-safe speed, and strict security-boundary exclusion on JSON import/export). |
| **Maps Car Projection JUnit Suite** | `.\gradlew :extensions:maps-car:test` | **PASS (Exit 0)** | Verifies native Android Auto / Gearslip / DriveDeck projection framing, host policy authentication, and session lifecycle. |
| **AnimalSniffer Android API 26 Check** | `.\gradlew :patches:buildAndroid :patches:checkAndroidApi` | **PASS (Exit 0)** | All **80** Kotlin Google Maps patches pass Android API 26 binary compatibility with zero signature violations. |
| **Shared-Device FIFO Coordinator Suite** | `python tools/device-coordinator/test_device_coordinator.py` | **PASS (3/3 suites, 3.48s)** | Verifies OS named mutex race serialization, strict FIFO head promotion, dead-owner recovery, SHA-256 hashed tokens, `queue_secret`, fail-closed state, and blocked disruptive ADB subcommands. |

---

## 2. Strict APK Patching, Cross-DEX Verification & Signing

| Build Profile | Patches Applied | Morphe CLI Flags | Cross-DEX Hierarchy (`dexdump`/`d8`) | `apksigner v2` | Static Non-Root Audit |
|---|---|---|---|---|---|
| **Default Stable (`app.zaxor.android.apps.maps`)** | **68 / 68** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,710` classes across `14` DEX files)** | **Verifies** | `43` perms (`0` forbidden), `0` root tokens across all `14` DEX files |
| **Full Opt-In (`app.zaxor.android.apps.maps.microg`)** | **79 / 79** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,710` classes across `15` DEX files)** | **Verifies** | `54` perms (`0` forbidden), `0` root tokens across all `15` DEX files; `versionCode=2147483647`; `res/8GD.xml` (`0x7f170033`) merged cleanly with `cleartextTrafficPermitted="false"` + `system` + `user overridePins="true"` |

*(Only `Add original microG support` is excluded from the 79-patch opt-in combo because it is mutually exclusive with `Add microG-RE support`.)*

---

## 3. Real-Device End-to-End Acceptance Verification (`49d8c506`, Xiaomi 12T Pro, Android 15)

Executed on the **exact final signed Wave 3 APKs above** under exclusive FIFO ownership (`coordinator_job_id: job-f9694428cab9`, cleanly released `ok=True`). The app ran strictly as an unprivileged Android user app (`app_uid: 10351`, installed via standard non-root `adb install`).

| # | Acceptance Gate | Result | Measured Evidence |
|---|---|---|---|
| 1 | **Clean Non-Root Streamed Install (68-Patch Default)** | **PASS** | `adb install zaxor_maps_wave3_default.apk` succeeded in **`10.61s`** (`Performing Streamed Install / Success`). |
| 2 | **Cold Launch & Unprivileged Sandbox** | **PASS** | Cold start **`1,122 ms`**, PID `20706`, unprivileged **`app_uid: 10351`**, `0 FATAL EXCEPTION`, `0` linkage/VerifyError across `3,487` startup Logcat lines. |
| 3 | **Warm Launch & Memory Footprint** | **PASS** | Warm launch **`210 ms`**, **`284,282 KB` (`277.6 MB`)** Total PSS. |
| 4 | **Account Sheet → Customization Hub (User Tap)** | **PASS** | Tapped `selected_account_disc` → verified `Customization` & `Local saved` rows → opened **Zaxor Maps Customization Hub** cleanly. |
| 5 | **Hub Live Search Wave 3 (`gpx` + `pip`)** | **PASS** | Typing `gpx` matched Wave 3 GPX Trip Recorder; typing `pip` matched Picture-in-Picture (`gpx_matched: true`, `pip_matched: true`). |
| 6 | **Keep Screen Awake + Live HUD + Brightness Boost 90% + Night Dimmer 35% + Immersive + Cold-Restart Persistence** | **PASS** | Toggled all 5 live → verified **`fl=KEEP_SCREEN_ON`** + **`brt=0.9`** in `dumpsys window` + live HUD pill → survived **`am force-stop`** cold restart (`keep_screen_on: true`, `brightness: 0.9`, `hud_persist: true`). |
| 7 | **Wave 3 Privacy Shield (`FLAG_SECURE`) & App Lock Row** | **PASS** | Verified Biometric/PIN App Lock row visible; selected Full Shield → verified **`SECURE`** flag live on `MapsActivity` window (`fl=KEEP_SCREEN_ON LAYOUT_IN_SCREEN SECURE ...`). |
| 8 | **Wave 3 Virtual GPS Teleport Pin (Tokyo) Live in HUD** | **PASS** | Selected Teleport Pin → Tokyo (`35.676192, 139.650311`) → verified **`0 km/h` / `[VIRTUAL] -- · -- · ±8m`** displayed live in HUD (`hud_virtual_badge_visible: true`). |
| 9 | **Wave 3 Master Pause Full Lifecycle (ON → OFF)** | **PASS** | Master Pause ON cleared `FLAG_KEEP_SCREEN_ON`, `FLAG_SECURE`, `screenBrightness`, and detached Live HUD; Master Pause OFF restored all 4 cleanly (`keep_awake_restored: true`, `flag_secure_restored: true`, `brightness_restored: true`, `hud_restored: true`). |
| 10 | **Wave 3 Navigation Controls Visibility** | **PASS** | Verified Speed Limits unlock, 3D Buildings in Nav unlock, GPX 1.1 Trip Recorder + SAF `.gpx` export, and Navigation Audio Channel visible in `Điều hướng, HUD & Giọng nói`. |
| 11 | **Wave 3 Live Diagnostics (All 14 Default Modules + 12 Live Hook Hits), SAF `.json`, VI↔EN & Safe Reset** | **PASS** | Verified SAF `.json` backup/restore rows, **0 missing Wave 3 `[v]` modules**, **0 missing expected hook hits** (`installer.spoofed: 3`, `scalebar.always: 3`, `nav_3d_buildings.unlocked: 1`, `virtual_loc.teleport: 2`, `comfort.brightness: 3`, `comfort.dimmer: 3`, `display.immersive: 4`, `privacy.recents_blank: 13`, `privacy.flag_secure: 13`, `keep_awake.on: 3`, `hud.attached: 1`, `tts.warmed: 1`), switched live to English, and confirmed Safe Reset cleared `KEEP_SCREEN_ON`, `SECURE`, and `screenBrightness`. |
| 12 | **Live Maps `geo:` Search & Zero Sponsored Cards** | **PASS** | `geo:0,0?q=Hoan+Kiem+Lake+Hanoi` loaded real results (`Hồ Hoàn Kiếm`, `4,7 sao (13.355)`, `Hoàn Kiếm, Hà Nội`) with **0** sponsored cards. |
| 13 | **Full-Session Logcat Hygiene** | **PASS** | **`57,015` Logcat lines** scanned across entire 14-gate run: **`0` FATAL EXCEPTION**, **`0` VerifyError / NoSuchMethodError / NoSuchFieldError / ClassNotFoundException / Resources$NotFoundException / LinkageError**. |
| 14 | **79-Patch Full Opt-In Side-by-Side Install, `versionCode=2147483647` & Launch** | **PASS** | `app.zaxor.android.apps.maps.microg` installed side-by-side, verified `versionCode=2147483647` on device, cold-launched with PID alive and `0` fatals, then cleanly uninstalled. |

---

## 4. Independent Specialist Reviews (Wave 2 + Wave 3)

- **Wave 2 & Wave 3 Independent Senior Code Reviews (`code-reviewer`):** Reviewed every Zaxor Java class, Kotlin patch, and coordinator script. Remediated 100% of Critical, High, Medium, and Low findings across both waves (Wave 3 highlights: `MapsWindowSecurity` process-wide `ActivityLifecycleCallbacks` + per-`Window` `FLAG_SECURE` bitmask arbitrator, `MapsAppLock` anti-cancel-loop + stale `keyguardInFlight` recovery + secondary Activity coverage, `MapsScreenComfort` z-order below lock shield, `MapsDisplayControl` API 30 + legacy flag cleanup, `MapsVirtualLocation` O(1) modular longitude normalization + `transformList` + `synthesizeTeleportLocation`, `MapsCoordToolkit` `nextDown(180.0)` OLC clamp, `MapsGpxRecorder` synchronized standalone coarse-fallback listener + NaN-safe speed + async SAF `"wt"` export, `MapsLiveHud` Teleport-without-GPS-permission refresh, and `findMapsActivityMethod` `returnType == "V"` validation).
- **Wave 2 & Wave 3 Independent Security & Privacy Audits (`security-auditor`):** Confirmed **0 root tokens** and **0 forbidden permissions**; remediated 100% of findings across both waves (Wave 3 highlights: App Lock immune to Master Pause & fail-closed on secure devices + accessibility view hiding + auth-gated settings disable/timeout-weaken/reset, exclusion of `MASTER_PAUSE`/`APP_LOCK_*`/`PRIVACY_SHIELD_MODE`/`VIRTUAL_LOC_*` from JSON backup/import + strict `map_region`/`location_source`/`nav_tile_*` validators, API 33+ `IS_SENSITIVE` clipboard flag on coordinates, XML 1.0 control-char stripping & 256 KB share cap in GPX, real extras/altitude/bearing stripping in Virtual GPS, and `cleartextTrafficPermitted="false"` in `TrustUserCertificatesPatch`).
