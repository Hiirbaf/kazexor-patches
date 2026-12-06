# Locket Widget (`com.locket.Locket`) — Engineering, Research & Verification Report

- **Target Application:** Locket Widget (`com.locket.Locket`)
- **Supported Versions:** `1.247.3` (`versionCode 636`, primary) and `1.247.1`
- **Architecture:** Non-root Morphe patch suite (DEX Smali + Hermes Bytecode `HBC v96` single-pass engine + Android Resources/Manifest + bilingual VI/EN Android extension)
- **Final Scale:** **80 Morphe patches** (`77` enabled by default + `3` opt-in), **79 runtime features**, **60 structured options**, **27 Hermes JS bridge wire keys**
- **Exact Verified APK Artifact:** `locket-1.247.3-zaxor-wave6.apk`
- **Exact Verified APK SHA-256:** `24fb4a5a6927d53a48499d08d0b6730f4b92d9a9ea69d23208ec9bb84d6f72f5`
- **Verification Date:** `2026-12-06`
- **Test Device:** Xiaomi 12T Pro (`22081212G`, serial `49d8c506`, Android 15 / API 35, `arm64-v8a`)

---

## 1. Ecosystem Research Inventory

Public repositories and community issues audited during feature discovery and clean-room non-root engineering:

| Source | License / Type | Key Capabilities Analyzed | Integration Outcome |
| :--- | :--- | :--- | :--- |
| [`RyuuseiAkira/locket-patches`](https://github.com/RyuuseiAkira/locket-patches) | GPL-3.0 (Morphe) | HBC v96 single-pass rewriter, Always-on flash, Selfie screen-flash boost, Video playback & data saver, App/Chat biometric lock, Local friend feed & notification mute, Bulk save moments, Chat export, Default start tab, Settings backup/restore, Viewfinder drawer, Remote Config explorer | Cleanly integrated & hardened with bilingual VI/EN UI, Android 15 inset safety, biometric action gates, and live runtime toggles |
| [`toidicakhia/morphe-app-patches`](https://github.com/toidicakhia/morphe-app-patches) (incl. Issue #47, PRs #66 & #68) | GPL-3.0 (Morphe) | Firebase `X-Android-Cert` spoofing, live mic toggle + `RECORD_AUDIO`, friend username display, extra decorative caption presets, VisionCamera `FHD_4_3` cap, speed-first JPEG fallback, SSL pinning bypass, upload size debug, `locket.cam` lookup | Integrated & expanded into full bilingual presets + Studio Pro custom caption manager |
| [`dfnt-notsuy/Forket-APKs`](https://github.com/dfnt-notsuy/Forket-APKs) | Research reference | Packaging & re-signing compatibility constraints across Locket releases | Informed non-root APK signing and resource integrity checks |
| [`birrii/locket-gold-lsposed`](https://github.com/birrii/locket-gold-lsposed) | Research reference (Xposed/LSPosed) | Gold entitlement surface & runtime hooks | Re-engineered as 100% rootless Morphe DEX + HBC patches (zero LSPosed/root dependency) |
| [`doi2523/Client-Locket-Dio`](https://github.com/doi2523/Client-Locket-Dio) & [`leanhminh2104/locketlam`](https://github.com/leanhminh2104/locketlam) | Research reference (Web clients) | Vietnamese caption styles, Studio photo framing, color palettes, metadata workflows | Clean-room native Android implementation (`LocketPhotoProcessor`, `VietnameseCaptionPresetsPatch`, `LocketCustomCaptionsDialog`) |

---

## 2. Patch Expansion Summary (`57 -> 80` Patches, `+23` New Non-Root Patches)

### Wave 5 — Camera Studio, Capture Reliability, Privacy & Utilities (`+19` Patches)
1. `AlwaysOnTorchPatch` — Continuous viewfinder rear torch (`AlwaysOnTorchRewriter.kt`).
2. `AutoSaveSentMomentsPatch` — Automatic MediaStore gallery archive of sent photos (`LocketAutoSaveSent.java`).
3. `CapCameraPhotoResolutionPatch` — Caps VisionCamera resolution to `FHD_4_3` to eliminate slow huge captures.
4. `FasterPhotoFallbackPatch` — Speed-first photo capture fallback pipeline.
5. `ForceJpegUploadsPatch` — Enforces reliable JPEG upload encoding.
6. `LiveCameraFiltersPatch` — **Studio Pro** color grading, analog film emulation (Portra / Kodak Gold / Fuji Superia / Cinestill / B&W), tiled grain, and Polaroid / Cinema Matte borders (`LocketPhotoProcessor.java`).
7. `NoCropGalleryFitPatch` — Letterbox / blur-fill gallery imports without forced center cropping.
8. `RetroDateStampPatch` — Authentic 90s film / minimal date stamps (automatically deduplicated on Polaroid date frame).
9. `SelfieScreenFlashPatch` — Front-camera full-brightness warm/cool ring screen flash (`LocketScreenFlash.java`).
10. `VideoPlaybackControlPatch` — Video autoplay, mute-by-default, and data-saver playback controls.
11. `VietnameseCaptionPresetsPatch` — Curated Vietnamese & bilingual decorative caption presets + user-defined custom caption pill manager (`LocketCaptionPresets.java`, `LocketCustomCaptionsDialog.java`).
12. `MonthlyRewind247Patch` — Unlocks Monthly Rewind / Recap views year-round.
13. `AppChatLockPatch` — Biometric / device-credential lock for App launch and Chat entry, plus privileged action gating (`LocketAppLock.java`).
14. `BypassRecaptchaGatesPatch` — Opt-in / configurable handling for reCAPTCHA check gates on re-signed builds.
15. `ChatExportPatch` — Local conversation transcript exporter (`LocketChatExporter.java`, `LocketChatExportDialog.java`).
16. `FriendNotificationMutePatch` — Per-friend push notification suppression.
17. `LocalFriendMutePatch` — Local per-friend feed muting with interactive picker (`LocketFriendMuteStore.java`, `LocketFriendMuteDialog.java`).
18. `BulkSaveMomentsPatch` — Batch export of cached / historical moments to MediaStore (`LocketBulkSaveManager.java`, `LocketBulkSaveDialog.java`).
19. `DefaultStartTabPatch` — Selectable launch tab (`Camera`, `History`, `Chat`).

### Wave 6 — Display Fluency, Deep Privacy & Minimal Widget (`+4` Patches + Storage Manager)
20. `HighRefreshRatePatch` — Locks Activity WindowManager to `120 Hz` / `90 Hz` / `Max` / `System` (`LocketDisplayRefresh.java`).
21. `NotificationPrivacyShieldPatch` — Three-hook notification sanitizer (`NotificationManager.notify`, `NotificationManagerCompat.notify`, and Firebase Messaging `"Showing notification"` display helper) masking sender/caption content on lockscreen or always (`LocketNotificationPrivacy.java`).
22. `RecentsPrivacyShieldPatch` — Masks Locket in Android Overview/Recents via API 33+ `Activity.setRecentsScreenshotEnabled(false)` with clean fallback handling on API 26–32 (`LocketLifecycle.java`).
23. `CleanMinimalWidgetPatch` — Strips caption pills, frames, and overlay chrome from the Home Screen AppWidget (`LocketCleanWidget.java`) using dynamic verified-dead local register injection.
- **In-App Cache & Storage Manager** (`LocketCacheManager.java`, `LocketCacheDialog.java`) — Categorized live cache inspection & one-tap cleanup (with Glide `clearDiskCache()` reflection and canonical-path symlink traversal guards).

---

## 3. Root-Cause Bug Fixes & Hardening

### Critical Real-Device Crashes Caught & Fixed on Xiaomi 12T Pro (Android 15 / API 35)
1. **`LocketBackupDialog` Android 15 `DecorView` NullPointerException (`VERIFIED FIXED`)**
   - **Root cause:** `onCreate()` invoked `window.getInsetsController()` before `setContentView(backdrop)` materialized `PhoneWindow.mDecor`, throwing NPE on API 35 whenever Settings Backup/Restore was opened.
   - **Fix:** Moved `WindowInsetsController` and cutout configuration after `setContentView(backdrop)` and explicit `window.getDecorView()` initialization.
   - **Post-fix evidence:** Live E2E opened `LocketBackupDialog` cleanly (`15` UI nodes rendered, `0` crashes).

2. **`DisableTrackingPatch` Master Pause / Toggle-OFF Cold-Start Crash (`VERIFIED FIXED`)**
   - **Root cause:** `DisableTrackingPatch.kt` previously patched `Ljf/b.<init>(Context)` with an unconditional `return-void` (leaving `this.b` `FirebaseAnalytics` and `this.c` `AmplitudeClient` permanently `null`), while virtual methods like `Ljf/b.b(Application)` were conditionally guarded by `isActive("disable_tracking")`. Turning **Master Pause ON** (`lp_paused=true`) or disabling **Disable tracking** and restarting crashed `MainActivity.onCreate()` with `NullPointerException` on `q6.g.B(Application)`.
   - **Fix:** Guarded `Ljf/b.<init>` with `isActive(DISABLE_TRACKING)` AND added per-field null checks (`sdkFields`, safely bounded for `localRegisterCount in 1..15`) on all void virtual methods so live toggles mid-session cannot dereference uninitialized SDK fields.
   - **Post-fix evidence:** Scenario B E2E (toggles OFF + Master Pause ON + cold restart) passed cleanly (`paused=true`, `0` crashes).

### Independent Code-Review & Security-Audit Hardening (`VERIFIED FIXED`)
- **API 26–32 Recents / Screenshot Deadlock (`LocketLifecycle.java`, `LocketDisplayRefresh.java`):** Prevented `FLAG_SECURE` conflicts on pre-API-33 devices while keeping API 33+ `setRecentsScreenshotEnabled(false)` non-intrusive to user screenshots.
- **App/Chat Lock Bypass Closure (`LocketAppLock.java`, `LocketPatchesDialog.java`, `LocketBackupDialog.java`, `LocketChatExportDialog.java`):** Fail-closed `onChatLockCancelledOnUi` if user remains in chat; added `authenticateAction(...)` biometric/PIN gate before disabling `APP_CHAT_LOCK`, enabling Master Pause while lock is active, exporting chat transcripts, or exporting the anti-unsend vault.
- **Notification Privacy Shield (`LocketNotificationPrivacy.java`, `NotificationPrivacyShieldPatch.kt`):** Added dynamic 3rd hook on FCM `"Showing notification"` helper (`sanitizeNotificationWithAppContext`), fail-closed `MODE_ALWAYS` scrub, lockscreen keyguard masking even when OS notification redaction is disabled, API 26+ channel preservation, group/sortKey/timeout/priority preservation, and `invoke-static/range {p1 .. p3}` + `!STATIC` safety guards.
- **Widget Patch Register Safety (`CleanMinimalWidgetPatch.kt`, `LocketCleanWidget.java`):** Replaced hardcoded `v1` with a verified dead-local register scanner; added `locket_remote_frame`, `locket_frame`, and `locket_review_caption_view_{lg,md,sm}` with per-package view ID caching.
- **Studio Pro Rendering Pipeline (`LocketPhotoProcessor.java`):** Applied color grading and analog film emulation to foreground photo *before* compositing Polaroid / Cinema Matte borders, skipped duplicate corner date stamp on `polaroid_date`, replaced per-pixel noise loop with crisp `128x128` `BitmapShader` tiled dynamic-seed grain, copied `Bitmap.Config.HARDWARE` to `ARGB_8888`, clamped shadow radius `<= 25f`, and guaranteed bitmap recycling on exceptions.
- **Cache Cleanup Containment (`LocketCacheManager.java`, `LocketCacheDialog.java`):** Extension-first bucket classification (`media_*.jpg` -> `temp`), canonical-path symlink escape guard, reflective `Glide.get(ctx).clearDiskCache()`, single-thread executor + `AtomicBoolean` re-entrancy guard, and Android 15 `WindowInsets` + cutout layout.
- **JSON/Smali Escaping & Log Privacy (`LocketCaptionPresets.java`, `LocketBackupManager.java`, `LocketOverlayFallback.java`, `LocketUploadDebug.java`):** Full `< 0x20` control-char escaping, hard caps (`16` custom captions / `48` chars / `12`-code-unit emoji filter), 2 MB clipboard cap, `customCaptionsSpec` sanitization on import, `LocketUnsentStore.pruneNow()`, and stripped raw location queries and Firebase `storageUrl` tokens from diagnostic logs.
- **Shared-Device FIFO Coordinator (`tools/locket-device-coordinator/locket_device_coordinator.py`):** 64-bit `ctypes.WinDLL("kernel32", use_last_error=True)` with `wintypes` prototypes, `owned` guard before `ReleaseMutex`, directory-hash mutex naming, `secrets.token_hex(24)` + `hmac.compare_digest`, redacted status/enqueue tokens, dead-PID + `stale_sec` eviction, dead-head queue pruning, WinError 5 `os.replace` retry, corrupt JSON quarantine, forbidden ADB subcommand blocklist + timeouts, dynamic `adb` discovery (zero hardcoded host paths), and `4/4` passing unit tests.

---

## 4. Forensic Build & Static Verification Matrix

All checks below ran directly against the final compiled bundle and final patched APK (`SHA-256: 24fb4a5a6927d53a48499d08d0b6730f4b92d9a9ea69d23208ec9bb84d6f72f5`):

| Verification Gate | Result | Exact Evidence |
| :--- | :--- | :--- |
| Gradle JVM Unit Tests (`:extensions:locket:test` & `:patches:test --tests "app.zaxor.patches.locket.*"`) | **VERIFIED PASS** | All tests passed (including `LocketWave6Test`, `LocketPhotoProcessorTest`, `LocketCaptionPresetsTest`, `LocketAutoSaveSentTest`, `ExtensionSyncTest`, `CommunityIntegratedPatchesTest`, `HighQualityMediaPatchTest`) |
| Android API Signature Check (`:patches:checkAndroidApi`) | **VERIFIED PASS** | Zero forbidden JDK APIs above min API 26 |
| Morphe CLI `--validate` (DEFAULT-77) | **VERIFIED PASS** | Patched cleanly in `5.0s` (`77` default patches) |
| Morphe CLI `--validate` (ALL-80) | **VERIFIED PASS** | Patched cleanly (`80/80` patches) |
| Isolated `--exclusive --validate` (8 target packs) | **VERIFIED PASS** | `8/8` isolated runs passed |
| `VerifyAllDexLinks` (DEFAULT-77) | **VERIFIED PASS** | `7` DEX files, `45,028` total classes, `468` `app.zaxor.*` Locket classes, `5,447` invokes, **`broken=0`** |
| `VerifyAllDexLinks` (ALL-80) | **VERIFIED PASS** | `468` `app.zaxor.*` Locket classes, `5,451` invokes, **`broken=0`** |
| Hermes Bytecode `HBC v96` Integrity (`VerifyHbcSha1`) | **VERIFIED PASS** | `magic=0x1f1903c103bc1fc6`, `version=96`, `fileLength=10744800`, `actualLen=10744800`, **`sha1Match=true`** |
| APK Signature Verification (`apksigner verify`) | **VERIFIED PASS** | `Verifies`, `APK Signature Scheme v2: true` |
| Vector Drawables Resource Audit | **VERIFIED PASS** | `43/43` present (`missing=[]`) |
| Bilingual `LocketI18n` Coverage Audit | **VERIFIED PASS** | `79/79` features + `60/60` options (`missingTitle=[]`, `missingSub=[]`) |
| FIFO Coordinator Unit Tests (`test_locket_device_coordinator.py`) | **VERIFIED PASS** | `4/4` tests OK (`0.111s`) |

---

## 5. Real-Device Acceptance Testing (Xiaomi 12T Pro — Android 15 / API 35)

Executed under coordinated exclusive FIFO lock (`job-1632ddfcb462`) synchronized across all active host coordinators with zero collisions; user's original `locket_patches_prefs.xml` was backed up before tests and cleanly restored afterward.

### Runtime Telemetry
- **Installed On-Device APK SHA-256:** `24fb4a5a6927d53a48499d08d0b6730f4b92d9a9ea69d23208ec9bb84d6f72f5` (exact match to build output)
- **Process Sandbox Proof:** `uid=u0_a296`, `su=NO_SU` (unprivileged Android app sandbox; zero root access granted to `com.locket.Locket`)
- **Cold Launch Time:** `379 ms`
- **Warm Resume Time:** `157 ms`
- **Steady Memory (Total PSS):** `513,948 KB` (`~502 MB`)
- **Uncaught Exceptions / Fatal Crashes / ANRs:** **`0`** across all 19 checks

### End-to-End Test Matrix

| # | Test Case | Status | Observed Evidence |
| :--- | :--- | :--- | :--- |
| 1 | APK install & on-device SHA-256 binding | **VERIFIED PASS** | `sha256=24fb4a5a6927d53a48499d08d0b6730f4b92d9a9ea69d23208ec9bb84d6f72f5` |
| 2 | Unprivileged non-root UID check | **VERIFIED PASS** | `uid=u0_a296, su=NO_SU` |
| 3 | Cold boot + 120Hz WindowManager lock | **VERIFIED PASS** | `preferredRefreshRate=120.00001 preferredDisplayMode=2` |
| 4 | `LocketPatchesDialog` Vietnamese render | **VERIFIED PASS** | `26` visible text nodes, `0` crashes |
| 5 | Diacritic-insensitive search (`120hz`) | **VERIFIED PASS** | Matched `High Refresh Rate` setting |
| 6 | Diacritic-insensitive search (`thong bao day`) | **VERIFIED PASS** | Matched `Khiên ẩn nội dung thông báo đẩy` |
| 7 | Diacritic-insensitive search (`da nhiem`) | **VERIFIED PASS** | Matched `Ẩn màn hình Locket trong Đa nhiệm` |
| 8 | Diacritic-insensitive search (`widget man hinh`) | **VERIFIED PASS** | Matched `Widget màn hình chính tối giản` |
| 9 | `LocketCacheDialog` live storage scan | **VERIFIED PASS** | `Tổng bộ nhớ đệm: 29.6 MB (178 tệp)`, `0` crashes |
| 10 | `LocketCustomCaptionsDialog` create + persist | **VERIFIED PASS** | Saved `'Chill X0R'` to `locket_patches_prefs.xml` |
| 11 | `LocketBackupDialog` (post-Android-15 fix) | **VERIFIED PASS** | Opened cleanly (`15` nodes), `0` crashes |
| 12 | `LocketBulkSaveDialog` | **VERIFIED PASS** | Opened cleanly (`17` nodes), `0` crashes |
| 13 | `LocketChatExportDialog` | **VERIFIED PASS** | Opened cleanly (`42` nodes), `0` crashes |
| 14 | `LocketFriendMuteDialog` | **VERIFIED PASS** | Opened cleanly (`45` nodes, `110` real friends), `0` crashes |
| 15 | `LocketRemoteConfigDialog` | **VERIFIED PASS** | Opened cleanly (`30` nodes), `0` crashes |
| 16 | Live `VI -> EN` language switch | **VERIFIED PASS** | UI reloaded in English + `lp_language=en` persisted |
| 17 | Scenario A: Wave 6 ON + Studio Pro + 90Hz + Recents Shield + Custom Captions + Widget broadcast | **VERIFIED PASS** | `WM preferredRefreshRate=90.0 (modeId=3)`, `setRecentsScreenshotEnabled(false)`, `overlay_items_json` published (`74` keys), widget broadcast handled, `0` crashes |
| 18 | Scenario B: Toggles OFF + Master Pause ON (post-`DisableTrackingPatch` fix) | **VERIFIED PASS** | `setRecentsScreenshotEnabled(true)`, stock Hz restored, `paused=true`, `0` crashes |
| 19 | User prefs restoration + BG/FG lifecycle + clean 120Hz boot | **VERIFIED PASS** | Original prefs restored, temp backup deleted, `cold=379ms`, `warm=157ms`, `pss=513948KB`, `0` crashes |

### Honest Runtime Limitations & External-Trigger Disclosure
To preserve 100% factual accuracy, the following paths were verified via **unit tests + static DEX/HBC bytecode link validation**, not via live remote server/hardware injection during automated testing:
- **Live inbound FCM push notification delivery (`NotificationPrivacyShieldPatch` / `FriendNotificationMutePatch`):** All 3 hook sites (`NotificationManager.notify`, `NotificationManagerCompat.notify`, and FCM display helper) verified with `0` broken DEX links and unit-tested (`LocketWave6Test`), but an unsolicited real-time server push from another user account was not triggered during the automated harness.
- **Physical rear/front camera optical shutter capture (`LiveCameraFiltersPatch`, `RetroDateStampPatch`, `AutoSaveSentMomentsPatch`, `SelfieScreenFlashPatch`, `AlwaysOnTorchPatch`):** Image-processing pipeline, Polaroid/Cinema Matte compositing, tiled grain, date stamping, and MediaStore save logic are verified via JVM unit tests (`LocketPhotoProcessorTest`, `LocketAutoSaveSentTest`, `LocketWave6Test`) and DEX/HBC link audits; live shutter upload to friends was intentionally skipped to avoid spamming the user's real Locket friends feed.
- **Live server-triggered reCAPTCHA challenge (`BypassRecaptchaGatesPatch`):** Bytecode hook verified (`0` broken links); live server reCAPTCHA challenge did not trigger during normal session sign-in.
- **Non-Root Production Compatibility & Emulator Disclosure:** Zero root/Magisk/KernelSU/`su`/Xposed APIs exist anywhere in `extensions/locket/**` or `patches/src/main/kotlin/app/zaxor/patches/locket/**`. Runtime execution inside an unprivileged app sandbox (`uid=u0_a296`, `su=NO_SU`) was directly proven on the physical Xiaomi 12T Pro. **No local Android Emulator AVD is installed on this Windows host**, so a separate emulator boot was not performed; root on the physical test device was used strictly by the external ADB test harness for backup/restore of prefs and forensic inspection.
