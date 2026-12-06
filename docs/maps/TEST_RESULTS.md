# Google Maps (`com.google.android.apps.maps`) — Verification & Test Results

> **Verified Supported APKs (`COMPATIBILITY_MAPS`):**
> - **`26.47.00.1022347503`** (`versionCode: 1068892333`, `minSdk: 29`, `arm64-v8a`, Google LLC official sig `7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053`)
> - **`26.44.06.1006895251`** (`versionCode: 1068856906`, `minSdk: 29`, `arm64-v8a`)
>
> **Final Tested Wave 4 APKs (All 4 Passed `--validate --verify-with-sdk` + `apksigner v2` + Non-Root Audit):**
> 1. **`26.47.00` Default (80/80 default patches):** `app.zaxor.android.apps.maps` — `105,736,039` bytes — SHA-256: `900b0f4b8f389ce85137b40685331be295978bd62c0e12f015db19020b914fc8`
> 2. **`26.47.00` Full Opt-In (91/91 compatible patches):** `app.zaxor.android.apps.maps.microg` (`vc=2147483647`) — `106,117,915` bytes — SHA-256: `63c0f612d92d9e4fa7565fd9171ee5e6f63092cae5278978c2e8bfa7a8f468bb`
> 3. **`26.44.06` Default (80/80 default patches):** `app.zaxor.android.apps.maps` — `275,454,662` bytes — SHA-256: `4a3d608ea72935c6542cdb2de47e81427912a2127d9da702507a3f692074889b`
> 4. **`26.44.06` Full Opt-In (91/91 compatible patches):** `app.zaxor.android.apps.maps.microg` (`vc=2147483647`) — `275,771,002` bytes — SHA-256: `365edc0093f2c6756a0b7072900adf6f28e506ad36d13b0bc92aa424454aad9b`

---

## 1. Automated Unit Tests, API Compliance & Coordinator Suite

| Suite | Command | Result | Highlights |
|---|---|---|---|
| **Maps Java Extension JUnit Suite** | `.\gradlew :extensions:maps:test` | **PASS (Exit 0)** | Full Wave 1–4 regression suite covering all Wave 1–3 modules PLUS all Wave 4 helpers (`MapsExternalLinks` strict `java.net.URI` authority/port/userinfo checks, 15-decimal IEEE-754 anchored coords, street-address preservation, Bing multi-leg `rtp`, legacy OSM `?lat=&lon=`, 8-char Plus Code, BiDi stripping; `MapsParkingSpot` paren/BiDi sanitization & overflow-safe countdown; `MapsTripComputer` Haversine, `NaN`/Infinity safety, glitch rejection, long-pause re-anchor & fuel/EV cost; `MapsScreenComfort` midnight-wrap & daytime schedule; `MapsMapUiTweaks.scaleDensityDpi`; `MapsVietnamAlerts` scoped allowlist; `ZaxorMapsPrefs` `parking_*` & security-boundary denylist + strict `trip_currency` rejection). |
| **Maps Car Projection JUnit Suite** | `.\gradlew :extensions:maps-car:test` | **PASS (Exit 0)** | Verifies hardened `HostPolicy` recognized-host allowlist (rejects unknown apps even when UID matches), `NativeCarService` session/lifecycle & `MapsAppLock` fail-closed guard, and `ProjectionRenderer.nativeIntent()` untrusted extra stripping (`ProjectionSavedStateTest`). |
| **AnimalSniffer Android API 26 Check** | `.\gradlew :patches:buildAndroid :patches:checkAndroidApi` | **PASS (Exit 0)** | All **92** Kotlin Google Maps patches pass Android API 26 binary compatibility with zero signature violations. |
| **Shared-Device FIFO Coordinator Suite** | `python tools/device-coordinator/test_device_coordinator.py` | **PASS (3/3 suites, 3.48s)** | Verifies OS named mutex race serialization, strict FIFO head promotion, dead-owner recovery, SHA-256 hashed tokens, `queue_secret`, fail-closed state, and blocked disruptive ADB subcommands. |

---

## 2. Strict APK Patching, Cross-DEX Verification & Signing (All 4 Builds)

| Build Profile | Target Version | Patches Applied | Cross-DEX Hierarchy (`--validate --verify-with-sdk`) | `apksigner v2` | Static Non-Root Audit |
|---|---|---|---|---|---|
| **Default Stable (`app.zaxor.android.apps.maps`)** | `26.47.00.1022347503` | **80 / 80** (0 failed) | **OK (`73,750` classes across `14` DEX files)** | **Verifies** | `43` perms (`0` forbidden), `0` root tokens across all `14` DEX files |
| **Full Opt-In (`app.zaxor.android.apps.maps.microg`)** | `26.47.00.1022347503` | **91 / 91** (0 failed) | **OK (`73,750` classes across `15` DEX files)** | **Verifies** | `54` perms (`0` forbidden), `0` root tokens across all `15` DEX files; `versionCode=2147483647` |
| **Default Stable (`app.zaxor.android.apps.maps`)** | `26.44.06.1006895251` | **80 / 80** (0 failed) | **OK (`73,741` classes across `14` DEX files)** | **Verifies** | `43` perms (`0` forbidden), `0` root tokens across all `14` DEX files |
| **Full Opt-In (`app.zaxor.android.apps.maps.microg`)** | `26.44.06.1006895251` | **91 / 91** (0 failed) | **OK (`73,741` classes across `15` DEX files)** | **Verifies** | `54` perms (`0` forbidden), `0` root tokens across all `15` DEX files; `versionCode=2147483647` |

*(Only `Add original microG support` is excluded from the 91-patch opt-in combo because it is mutually exclusive with `Add microG-RE support`.)*

---

## 3. Real-Device End-to-End Acceptance Verification (`49d8c506`, Xiaomi 12T Pro, Android 15 — 17/17 PASS)

Executed on the **exact final signed Wave 4 APKs above** under exclusive FIFO ownership (`coordinator_job_id: job-a942325b5496`, cleanly released `ok=True`). Every APK ran strictly as an unprivileged Android user app (`app_uid: 10360`, installed via standard non-root `adb install`).

| # | Acceptance Gate | Result | Measured Evidence |
|---|---|---|---|
| 1 | **Clean Non-Root Streamed Install (`26.47.00` Default 80-Patch)** | **PASS** | `adb install zaxor_maps_wave4_2647_default.apk` succeeded in **`11.45s`** (`Performing Streamed Install / Success`). |
| 2 | **Cold Launch & Unprivileged Sandbox** | **PASS** | Cold start **`1,334 ms`**, PID `10223`, unprivileged **`app_uid: 10360`**, `0 FATAL EXCEPTION`, `0` linkage/VerifyError across `4,327` startup Logcat lines. |
| 3 | **Warm Launch & Memory Footprint** | **PASS** | Warm launch **`256 ms`**, **`293,290 KB` (`286.4 MB`)** Total PSS. |
| 4 | **Account Sheet → Customization Hub (User Tap)** | **PASS** | Tapped `selected_account_disc` → verified `Customization` & `Local saved` rows → opened **Zaxor Maps Customization Hub** cleanly. |
| 5 | **Hub Live Search Wave 4 (`vietmap` + `dpi`)** | **PASS** | Typing `vietmap` matched VietMap/WYN/Waze Mod Companion Setup; typing `dpi` matched Custom Display Density (`vietmap_matched: true`, `dpi_matched: true`). |
| 6 | **Keep Awake + Live HUD + Brightness 90% + Night Dimmer 35% + Immersive + Wave 4 UI Rows + Cold-Restart Persistence** | **PASS** | Verified Watermark, DPI & Auto Night Dimmer rows visible; toggled all 5 live → verified **`fl=KEEP_SCREEN_ON`** + **`brt=0.9`** + HUD pill → survived **`am force-stop`** cold restart (`keep_screen_on: true`, `brightness: 0.9`, `hud_persist: true`). |
| 7 | **Wave 4 Privacy Shield (`FLAG_SECURE`) & Hide Controls** | **PASS** | Verified Ask Maps, Video Autoplay & Surveys/Shake Feedback rows visible; selected Full Shield → verified **`SECURE`** flag live on `MapsActivity` window. |
| 8 | **Wave 4 Virtual GPS Teleport (Tokyo) & Offline Controls** | **PASS** | Verified 4G/5G Offline Mobile Data & External Map Links rows visible; selected Teleport Pin → Tokyo → verified **`[VIRTUAL]`** live in HUD. |
| 9 | **Wave 4 Master Pause Full Lifecycle (ON → OFF)** | **PASS** | Master Pause ON cleared `FLAG_KEEP_SCREEN_ON`, `FLAG_SECURE`, `screenBrightness`, and detached Live HUD; Master Pause OFF restored all 4 cleanly. |
| 10 | **Wave 4 Parking Spot Saver + Trip Computer Live HUD Badges** | **PASS** | Verified Speed-Cam Full Audio & Alert Options row visible; saved 60m Parking Spot + started Trip Computer → verified **`[VIRTUAL] [P 1h] TRIP 0.0km 0₫ · -- · -- · ±8m`** live in HUD! |
| 11 | **Wave 4 External Map Link Offline Rewrite (Apple Maps → `geo:`)** | **PASS** | Launched `https://maps.apple.com/?ll=21.028511,105.854165&q=Hoan%20Kiem%20Lake` into `MapsActivity` → `Status: ok`, PID alive, and `external_links.rewritten` recorded in Diagnostics. |
| 12 | **Wave 4 VietMap Live / WYN / Waze Mod Companion Row** | **PASS** | Opened `Camera tốc độ & Nguồn ngoài` → verified `VIETMAP LIVE / WYN / Waze Mod / xADAS` companion setup row visible cleanly. |
| 13 | **Wave 4 Live Diagnostics (All 12 Wave 4 Modules + All 9 Live Hook Hits), SAF `.json`, VI↔EN & Safe Reset** | **PASS** | Verified SAF `.json` rows, **`missing_wave4_modules: []`** (all 12 Wave 4 `[v]` modules present), **`missing_expected_hits: []`** (`keep_awake.on`, `hud.attached`, `privacy.flag_secure`, `comfort.brightness`, `comfort.dimmer`, `display.immersive`, `external_links.rewritten`, `parking.saved`, `trip_computer.started`), switched live to English, and confirmed Safe Reset cleared `KEEP_SCREEN_ON`, `SECURE`, and `screenBrightness`. |
| 14 | **Live Maps `geo:` Search & Zero Sponsored Cards** | **PASS** | `geo:0,0?q=Hoan+Kiem+Lake+Hanoi` loaded real results with **0** sponsored cards. |
| 15 | **Full-Session Logcat Hygiene (`26.47.00`)** | **PASS** | **`88,210` Logcat lines** scanned across entire 17-gate run: **`0` FATAL EXCEPTION**, **`0` VerifyError / NoSuchMethodError / NoSuchFieldError / ClassNotFoundException / Resources$NotFoundException / LinkageError**. |
| 16 | **91-Patch Full Opt-In (`26.47.00`) Side-by-Side Install, `versionCode=2147483647` & Launch** | **PASS** | `app.zaxor.android.apps.maps.microg` installed side-by-side, verified `versionCode=2147483647` on device, cold-launched with PID alive and `0` fatals, then cleanly uninstalled. |
| 17 | **Multi-Version Live Verification: `26.44.06.1006895251` Default 80-Patch Install, Launch & Hub** | **PASS** | Installed `zaxor_maps_wave4_2644_default.apk`, verified `versionName=26.44.06.1006895251`, cold-launched with PID alive, opened Zaxor Customization Hub cleanly on 26.44 with **`0` fatals / `0` linkage errors**, then restored `26.47.00` cleanly. |

---

## 4. Independent Specialist Reviews (Wave 2 + Wave 3 + Wave 4)

- **Wave 2, Wave 3 & Wave 4 Independent Senior Code Reviews (`code-reviewer`):** Reviewed every Zaxor Java class, Kotlin patch, and coordinator script across all waves. Remediated 100% of Critical, High, Medium, and Low findings (Wave 4 highlights: `HideMapWatermarkPatch` `addInstructionsAtLabel` + `move-object/from16` branch-label & 16-bit register safety, `TripComputerPatch` standalone `LocationListener` when Live HUD is OFF + long-pause/glitch re-anchor + synchronized `summaryLine`, `MapsExternalLinks` anchored full-precision coordinate regexes + Bing destination `lastIndexOf("pos.")` + legacy OSM `?lat=&lon=` + 8-char Plus Code, `NativeNavigationPatch` / `NativeContentBindings` `registerCount >= 4` + structural 26.47 detection + symmetric 26.47 validation, verified `IF_EQZ`/`IF_NEZ` polarity guards on Wave 4 bytecode patches, and `MapsScreenComfort` live foreground dusk/dawn boundary `Handler` timer).
- **Wave 2, Wave 3 & Wave 4 Independent Security & Privacy Audits (`security-auditor`):** Confirmed **0 root tokens** and **0 forbidden permissions** across all 4 APKs; remediated 100% of findings (Wave 4 highlights: `HostPolicy` strict recognized-host allowlist + `NativeCarService` fail-closed `MapsAppLock.isLockedOrUnauthenticated()` check + `ProjectionRenderer.nativeIntent()` untrusted extra stripping; `MapsExternalLinks` strict `java.net.URI` authority/port/userinfo checks + BiDi/ISO control stripping + path-scoped manifest `<intent-filter>`s + `MapsAppLock` fail-closed `onCreate`/`onNewIntent`; `MapsParkingSpot` fail-closed Teleport & Privacy Jitter handling + paren/BiDi note sanitization + `parking_*` PII backup exclusion; honest Companion Setup relabeling & Master Pause gating in `MapsVietnamAlerts`; and defense-in-depth `ZaxorMapsPrefs.isSensitiveKey()` + strict currency validation).
