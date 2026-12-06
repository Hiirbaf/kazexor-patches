# Google Maps (`com.google.android.apps.maps`) — Verification & Test Results

> **Target APK:** `com.google.android.apps.maps` `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`, `arm64-v8a`)  
> **Official Input Verification:** Verified Google LLC signature via `apksigner` (`7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053`)  
> **Final Tested Default APK (50/50 default patches):** `app.zaxor.android.apps.maps`  
> - **SHA-256:** `047826eb6dc5df84d11c35904dcb1945cce5d6a9007a7bbcdf8cc2434c559971`  
> - **Size:** `105,604,967` bytes  
> **Final Tested Full Opt-In APK (57/57 compatible patches):** `app.zaxor.android.apps.maps.microg`  
> - **SHA-256:** `ed8c3ae9e2969c6368f75ea78a4ece5eb0a0699fae8291a4c5eb97c2ed5ca58b`  
> - **Size:** `105,970,459` bytes

---

## 1. Automated Unit Tests, API Compliance & Coordinator Suite

| Suite | Command | Result | Highlights |
|---|---|---|---|
| **Maps Java Extension JUnit Suite** | `.\gradlew :extensions:maps:test` | **PASS (Exit 0)** | Verifies `SearchAds` (oneof case 5 + case 10 + Master Pause), `MapsCleanShare` (strict `URI` host check, regional domains, spoofed host rejection, trailing punctuation preservation), `MapsLiveHud.formatBearing` (incl. `359.8° -> N 0°`), `ZaxorMapsPrefs` allowlist export/import (rejects `proxy*`, Google email `Set<String>`, wrong types, clamps `elevate_nav_dp`), `BlitzerMobileCameras` bounds & `0.20°` grid snapping, `MapsBydVehicle` finite bounds, `VoiceSynthesisRouter.stripSsml`, `MapsPictureInPicture`, `MapsLiveUpdateControl`, `MapsRightNavButtons`, and `MapsCarModes.filterMismatchGuard`. |
| **Maps Car Projection JUnit Suite** | `.\gradlew :extensions:maps-car:test` | **PASS (Exit 0)** | Verifies native Android Auto / Gearslip / DriveDeck projection framing, host policy authentication, and session lifecycle. |
| **AnimalSniffer Android API 26 Check** | `.\gradlew :patches:buildAndroid :patches:checkAndroidApi` | **PASS (Exit 0)** | All 58 Kotlin Google Maps patches pass Android API 26 binary compatibility with zero signature violations. |
| **Shared-Device FIFO Coordinator Suite** | `python tools/device-coordinator/test_device_coordinator.py` | **PASS (3/3 suites, 3.48s)** | Verifies OS named mutex race serialization (4 concurrent contenders), strict FIFO head promotion, duplicate job prevention, dead-owner & dead-non-head crash recovery, SHA-256 hashed bearer tokens (never stored plaintext on disk), per-job `queue_secret` enforcement, fail-closed corrupt JSON handling, invalid serial rejection, and blocked disruptive ADB subcommands (`kill-server`, `disconnect`, `tcpip`, `root`, `reboot`, `reboot-bootloader`, `sideload`, `remount`, `forward`, `reverse`). |

---

## 2. Strict APK Patching, Cross-DEX Verification & Signing

| Build Profile | Patches Applied | Morphe CLI Flags | Cross-DEX Hierarchy (`dexdump`/`d8`) | `apksigner v2` | Static Non-Root Audit |
|---|---|---|---|---|---|
| **Default Stable (`app.zaxor.android.apps.maps`)** | **50 / 50** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,623` classes across `14` DEX files)** | **Verifies** | `42` perms (`0` forbidden), `0` root tokens across all `14` DEX files |
| **Full Opt-In (`app.zaxor.android.apps.maps.microg`)** | **57 / 57** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,623` classes across `15` DEX files)** | **Verifies** | `53` perms (`0` forbidden), `0` root tokens across all `15` DEX files |

*(Only `Add original microG support` is excluded from the 57-patch opt-in combo because it is mutually exclusive with `Add microG-RE support`.)*

---

## 3. Real-Device End-to-End Acceptance Verification (`49d8c506`, Xiaomi 12T Pro, Android 15)

Executed on the **exact final signed APKs above** under exclusive FIFO ownership (`coordinator_job_id: job-44e139d03ce9`, cleanly released upon completion). The app ran strictly as an unprivileged Android user app (`app_uid: 10326`, installed via standard non-root `adb install`).

| # | Acceptance Gate | Result | Measured Evidence |
|---|---|---|---|
| 1 | **Clean Non-Root Streamed Install** | **PASS** | `adb install zaxor-maps-26.47.00-default.apk` succeeded in **`10.71s`** (`Performing Streamed Install / Success`). |
| 2 | **Cold Launch & Unprivileged Sandbox** | **PASS** | Cold start **`1,117 ms`**, PID `13550`, unprivileged **`app_uid: 10326`**, `0 FATAL EXCEPTION`, `0` linkage/VerifyError across `3,613` startup Logcat lines. |
| 3 | **Warm Launch & Memory Footprint** | **PASS** | Warm launch **`216 ms`**, **`297,677 KB` (`290.7 MB`)** Total PSS. |
| 4 | **Account Sheet → Customization Hub (User Tap)** | **PASS** | Tapped `selected_account_disc` → verified both `Customization` and `Local saved` rows → opened **Zaxor Maps Customization Hub** cleanly via user tap. |
| 5 | **Hub Live Search (`pip`)** | **PASS** | Typing `pip` in Hub search immediately filtered categories to `Điều hướng, HUD & Giọng nói` (`Hình trong hình (PiP)`). |
| 6 | **Keep Screen Awake + Live GPS HUD + Cold-Restart Persistence** | **PASS** | Toggled both ON via real UI taps → verified **`fl=KEEP_SCREEN_ON`** in `dumpsys window` AND live **`0 km/h · -- · 0m · ±100m`** HUD pill → survived **`am force-stop`** cold restart (`persists_keep_awake_cold_restart: true`, `persists_live_hud_cold_restart: true`). |
| 7 | **Master Pause Full Lifecycle (ON → OFF)** | **PASS** | Master Pause ON cleared `FLAG_KEEP_SCREEN_ON` and detached Live GPS HUD; Master Pause OFF restored both cleanly (`keep_awake_restored: true`, `hud_restored: true`). |
| 8 | **Live Diagnostics, Bilingual VI↔EN, JSON Export & Safe Reset** | **PASS** | Live Diagnostics verified active `[v]` patch modules and live **`keep_awake.on` + `hud.attached`** hook counters; switched UI live to English; triggered allowlisted JSON export; confirmed Reset to Defaults (`keep_awake_off_after_reset: true`). |
| 9 | **Live Maps `geo:` Search & Zero Sponsored Cards** | **PASS** | `geo:0,0?q=Hoan+Kiem+Lake+Hanoi` loaded real results (`Hồ Hoàn Kiếm`, `4,7 sao (13.350)`, `Hoàn Kiếm, Hà Nội`) with **0** sponsored cards. |
| 10 | **Full-Session Logcat Hygiene** | **PASS** | **`56,547` Logcat lines** scanned across entire test run: **`0` FATAL EXCEPTION**, **`0` VerifyError / NoSuchMethodError / NoSuchFieldError / ClassNotFoundException / Resources$NotFoundException**. |
| 11 | **57-Patch Full Opt-In Side-by-Side Install & Launch** | **PASS** | `app.zaxor.android.apps.maps.microg` installed side-by-side alongside default build, cold-launched with PID alive and `0` fatals, then cleanly uninstalled. |

---

## 4. Independent Specialist Reviews

- **Independent Senior Code Review (`code-reviewer`):** Reviewed all 14 Zaxor Java classes, upstream extensions, Kotlin patches, and `device_coordinator.py`. Every Critical, High, Medium, and Low finding (including `Ltrw;->h` 2-register guard clobber, 6 parameter-register range checks, `MapsKeepAwake` native-flag preservation, `MapsLiveHud` `Activity` leak & GPS flicker, `ProviderSpeech` lifecycle, `VoiceSynthesisRouter` exact method binding, and `device_coordinator.py` fail-closed state) was fixed and re-verified.
- **Independent Security & Privacy Audit (`security-auditor`):** Verified zero root code and zero `QUERY_ALL_PACKAGES`; flagged JSON settings export/import hardening, Ditto WebView/redirect/zip/XML hardening, `MapsBydVehicle` authority verification & unstable client, `BlitzerMobileCameras` grid quantization & caps, `MapsCleanShare` strict `URI` host checks, `ElevenLabsClient`/`SavedStore` redirect & size caps, and `device_coordinator.py` hashed tokens & `queue_secret`. Every High, Medium, and Low finding was remediated and covered by automated regression tests.
