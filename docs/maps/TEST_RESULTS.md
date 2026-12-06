# Google Maps (`com.google.android.apps.maps`) — Verification & Test Results

> **Target APK:** `com.google.android.apps.maps` `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`, `arm64-v8a`)  
> **Official Input Verification:** Verified Google LLC signature via `apksigner` (`7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053`)  
> **Final Tested Default APK (54/54 default patches):** `app.zaxor.android.apps.maps`  
> - **SHA-256:** `007e42fad7686b250c0c6defa4b4d4eba0df472ff5bb7e80f738d6e225e80718`  
> - **Size:** `105,621,351` bytes  
> **Final Tested Full Opt-In APK (63/63 compatible patches):** `app.zaxor.android.apps.maps.microg`  
> - **SHA-256:** `4d9cce7266f249062fa46d67fa9b431c9727acb10b867ddf92d7f87b0be181e7`  
> - **Size:** `106,003,227` bytes

---

## 1. Automated Unit Tests, API Compliance & Coordinator Suite

| Suite | Command | Result | Highlights |
|---|---|---|---|
| **Maps Java Extension JUnit Suite** | `.\gradlew :extensions:maps:test` | **PASS (Exit 0)** | Verifies `SearchAds`, `MapsCleanShare`, `MapsLiveHud`, `ZaxorMapsPrefs` allowlist export/import, `BlitzerMobileCameras`, `MapsBydVehicle`, `VoiceSynthesisRouter`, `MapsPictureInPicture`, `MapsLiveUpdateControl`, `MapsRightNavButtons`, `MapsCarModes`, plus `MapsShortLinkExpander` strict URI/host validation & in-flight dedup, `MapsAudioRouting` stream/BYD selection, `MapsTtsEnhancement` Master Pause gating, `MapsBydMotionSensors` quarter-turn calibration, and `MapsEvBatteryIcon` percentage parser & color thresholds. |
| **Maps Car Projection JUnit Suite** | `.\gradlew :extensions:maps-car:test` | **PASS (Exit 0)** | Verifies native Android Auto / Gearslip / DriveDeck projection framing, host policy authentication, and session lifecycle. |
| **AnimalSniffer Android API 26 Check** | `.\gradlew :patches:buildAndroid :patches:checkAndroidApi` | **PASS (Exit 0)** | All 64 Kotlin Google Maps patches pass Android API 26 binary compatibility with zero signature violations. |
| **Shared-Device FIFO Coordinator Suite** | `python tools/device-coordinator/test_device_coordinator.py` | **PASS (3/3 suites, 3.48s)** | Verifies OS named mutex race serialization (4 concurrent contenders), strict FIFO head promotion, duplicate job prevention, dead-owner & dead-non-head crash recovery, SHA-256 hashed bearer tokens (never stored plaintext on disk), per-job `queue_secret` enforcement, fail-closed corrupt JSON handling, invalid serial rejection, and blocked disruptive ADB subcommands (`kill-server`, `disconnect`, `tcpip`, `root`, `reboot`, `reboot-bootloader`, `sideload`, `remount`, `forward`, `reverse`). |

---

## 2. Strict APK Patching, Cross-DEX Verification & Signing

| Build Profile | Patches Applied | Morphe CLI Flags | Cross-DEX Hierarchy (`dexdump`/`d8`) | `apksigner v2` | Static Non-Root Audit |
|---|---|---|---|---|---|
| **Default Stable (`app.zaxor.android.apps.maps`)** | **54 / 54** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,649` classes across `14` DEX files)** | **Verifies** | `42` perms (`0` forbidden), `0` root tokens across all `14` DEX files |
| **Full Opt-In (`app.zaxor.android.apps.maps.microg`)** | **63 / 63** (0 failed) | `--validate --verify-with-sdk` | **OK (`73,649` classes across `15` DEX files)** | **Verifies** | `53` perms (`0` forbidden), `0` root tokens across all `15` DEX files |

*(Only `Add original microG support` is excluded from the 63-patch opt-in combo because it is mutually exclusive with `Add microG-RE support`.)*

---

## 3. Real-Device End-to-End Acceptance Verification (`49d8c506`, Xiaomi 12T Pro, Android 15)

Executed on the **exact final signed APKs above** under exclusive FIFO ownership (`coordinator_job_id: job-435af0c305d1`, cleanly released upon completion). The app ran strictly as an unprivileged Android user app (`app_uid: 10334`, installed via standard non-root `adb install`).

| # | Acceptance Gate | Result | Measured Evidence |
|---|---|---|---|
| 1 | **Clean Non-Root Streamed Install** | **PASS** | `adb install zaxor-maps-26.47.00-default.apk` succeeded in **`14.22s`** (`Performing Streamed Install / Success`). |
| 2 | **Cold Launch & Unprivileged Sandbox** | **PASS** | Cold start **`2,022 ms`**, PID `25144`, unprivileged **`app_uid: 10334`**, `0 FATAL EXCEPTION`, `0` linkage/VerifyError across `5,675` startup Logcat lines. |
| 3 | **Warm Launch & Memory Footprint** | **PASS** | Warm launch **`233 ms`**, **`291,441 KB` (`284.6 MB`)** Total PSS. |
| 4 | **Account Sheet → Customization Hub (User Tap)** | **PASS** | Tapped `selected_account_disc` → verified both `Customization` and `Local saved` rows → opened **Zaxor Maps Customization Hub** cleanly via user tap. |
| 5 | **Hub Live Search (`pip`)** | **PASS** | Typing `pip` in Hub search immediately filtered categories to `Điều hướng, HUD & Giọng nói` (`Hình trong hình (PiP)`). |
| 6 | **Keep Screen Awake + Live GPS HUD + Cold-Restart Persistence** | **PASS** | Toggled both ON via real UI taps → verified **`fl=KEEP_SCREEN_ON`** in `dumpsys window` AND live **`0 km/h · -- · 0m · ±100m`** HUD pill → survived **`am force-stop`** cold restart (`persists_keep_awake_cold_restart: true`, `persists_live_hud_cold_restart: true`). |
| 7 | **Master Pause Full Lifecycle (ON → OFF)** | **PASS** | Master Pause ON cleared `FLAG_KEEP_SCREEN_ON` and detached Live GPS HUD; Master Pause OFF restored both cleanly (`keep_awake_restored: true`, `hud_restored: true`). |
| 8 | **Live Diagnostics, New Modules, Bilingual VI↔EN, JSON Export & Safe Reset** | **PASS** | Live Diagnostics verified all active `[v]` modules (including `[v] Device Certification Fix`, `[v] Short Maps Link Expander`, `[v] Navigation Audio Channel`, `[v] Navigation TTS Warmup & Synth`) and live **`keep_awake.on` + `hud.attached` + `tts.warmed: 1`** hook counters; switched UI live to English; triggered allowlisted JSON export; confirmed Reset to Defaults (`keep_awake_off_after_reset: true`). |
| 9 | **New Hub Controls Live (`Audio Channel` Picker & `TTS Warmup`)** | **PASS** | Opened `Điều hướng, HUD & Giọng nói` → verified TTS warmup toggle & opened `Chọn kênh âm thanh chỉ đường` dialog with all 5 channels (`Auto BYD 14/Stock`, `Alarm`, `Notification`, `Voice Call`, `Stock`), switched and restored cleanly. |
| 10 | **Live Maps `geo:` Search & Zero Sponsored Cards** | **PASS** | `geo:0,0?q=Hoan+Kiem+Lake+Hanoi` loaded real results (`Hồ Hoàn Kiếm`, `4,7 sao (13.352)`, `Hoàn Kiếm, Hà Nội`) with **0** sponsored cards. |
| 11 | **Full-Session Logcat Hygiene** | **PASS** | **`57,766` Logcat lines** scanned across entire test run: **`0` FATAL EXCEPTION**, **`0` VerifyError / NoSuchMethodError / NoSuchFieldError / ClassNotFoundException / Resources$NotFoundException**. |
| 12 | **63-Patch Full Opt-In Side-by-Side Install & Launch** | **PASS** | `app.zaxor.android.apps.maps.microg` installed side-by-side alongside default build, cold-launched with PID alive and `0` fatals, then cleanly uninstalled. |

---

## 4. Independent Specialist Reviews

- **Independent Senior Code Review (`code-reviewer`):** Reviewed all 14 Zaxor Java classes, upstream extensions, Kotlin patches, and `device_coordinator.py`. Every Critical, High, Medium, and Low finding (including `Ltrw;->h` 2-register guard clobber, 6 parameter-register range checks, `MapsKeepAwake` native-flag preservation, `MapsLiveHud` `Activity` leak & GPS flicker, `ProviderSpeech` lifecycle, `VoiceSynthesisRouter` exact method binding, and `device_coordinator.py` fail-closed state) was fixed and re-verified.
- **Independent Security & Privacy Audit (`security-auditor`):** Verified zero root code and zero `QUERY_ALL_PACKAGES`; flagged JSON settings export/import hardening, Ditto WebView/redirect/zip/XML hardening, `MapsBydVehicle` authority verification & unstable client, `BlitzerMobileCameras` grid quantization & caps, `MapsCleanShare` strict `URI` host checks, `ElevenLabsClient`/`SavedStore` redirect & size caps, and `device_coordinator.py` hashed tokens & `queue_secret`. Every High, Medium, and Low finding was remediated and covered by automated regression tests.
