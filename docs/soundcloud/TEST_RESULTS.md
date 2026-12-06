# SoundCloud Patch Suite — Verified Test & Benchmark Results

> **Execution Date:** 2026-12-06 (UTC+7)  
> **Branch:** `feat/soundcloud-patches` (isolated Git worktree `zaxor-patches-soundcloud` branched from `origin/main` `58646a7`)  
> **Toolchain:** Gradle 9.9.3 · Kotlin 2.4.21 · JDK 21 · Android SDK 35/36 · Build Tools 36.0.0 · Morphe Patcher 2.7.0 · Morphe Desktop CLI 2.6.3

---

## 1. Executive Verification Summary

| Verification Layer | Status | Result | Notes |
| :--- | :---: | :--- | :--- |
| **L1** Extension JVM Unit Tests (`:extensions:soundcloud:test`) | **PASS** | `8/8` JUnit 4 tests PASS | DSP, Settings JSON backup, URL cleaner, Crossfade, FGS guard, Stats, Widget Heart, Cache, PlayNext, SleepTimer, i18n, Auto, Reposts |
| **L2** Patch Contract & Non-Root/Compliance Audit (`:patches:test`) | **PASS** | `4/4` SoundCloud JUnit 5 tests PASS (all Zalo + Locket tests also PASS) | 33 patches verified, 1:1 Kotlin↔Java registry sync, zero forbidden DRM/bypass/root tokens across all 60+ files |
| **L3** Full Android Build, AnimalSniffer API 26 & `patches-list.json` | **PASS** | `BUILD SUCCESSFUL` | `:patches:buildAndroid`, `:patches:checkAndroidApi`, `:patches:generatePatchesList` — 147 total patches across 3 apps (57 Zalo, 57 Locket, 33 SoundCloud) |
| **L4** Morphe CLI Real Bundle Load (`list-patches`) | **PASS** | `33/33` SoundCloud patches loaded | Zero loader warnings/errors; options, defaults (`27 ON / 6 OFF`), and version targets verified |
| **L5** Host-Wide Shared-Device Coordinator Tests | **PASS** | `4/4` Python unittest PASS (`0.177s`) | Windows named mutex, FIFO ordering, simultaneous multi-thread contention, live-vs-dead PID crash recovery, disruptive ADB guard |
| **L6** Android 15 Physical Device Runtime Harness (`49d8c506`) | **PASS** | `15/15` on-device tests PASS (`422 ms`), `0` Logcat fatal/VerifyError | Executed under exclusive FIFO coordinator ownership on Xiaomi 12T Pro (`22081212G`, Android 15 / API 35, `arm64-v8a`), unprivileged app UID `10304`, visually verified VI Settings & Sleep Timer UIs, cleanly uninstalled |
| **L7** Stock `com.soundcloud.android` APK Patch & Launch | **BLOCKED** | External prerequisite missing | Official `com.soundcloud.android` (`2026.12.03-release`) APK/APKM is not present on workstation or device; unauthorized downloads & CAPTCHA bypassing are strictly prohibited |
| **L8** Unrooted Physical Hardware / Stock AVD Execution | **BLOCKED** | Environment limitation | No unrooted second device or Android Emulator AVD is installed; mitigated by running L6 under unprivileged non-root UID (`10304`) with zero privileged permissions + L2 static zero-root audit |

---

## 2. Built Artifact Checksums (SHA-256)

| Artifact | Size (bytes) | SHA-256 |
| :--- | ---: | :--- |
| `extensions/soundcloud/build/morphe/extensions/soundcloud.mpe` | `315,224` | `7D9CD86A6F8B38DFDB5149B3DFFB406F48A5FB426E56F06141D9973D4F959B3C` |
| `patches/build/libs/patches-1.0.3.mpp` | `3,743,815` | `16D57F074A4A3CE57239B44517EBFCFA8F414F64960702CC658B044A2FBAB6C4` |
| `zaxor-sc-harness-signed.apk` (temporary L6 harness, APK Sig v2+v3 verified, uninstalled after run) | `889,241` | `45DBA3D46D0624757654DF234EA3AE0B76689951B1E3980FA949A8D1D6937FC2` |

---

## 3. Real-Device Android 15 Verification Evidence (`L6`)

- **Physical Device:** Xiaomi 12T Pro (`22081212G`, product `diting`, serial `49d8c506`)
- **Build Fingerprint:** `Redmi/diting/diting:15/AQ3A.250226.002/OS3.0.3.0.VLFCNXM:user/release-keys`
- **OS / ABI:** Android `15` (API `35`), `arm64-v8a`
- **Process Privilege:** Standard unprivileged app UID `10304` (`appId=10304`), **zero** root requests, **zero** privileged manifest permissions
- **Coordinator Session:** `job-563216da5076` (enqueued FIFO pos 1 → exclusive token acquired → heartbeat refreshed → harness uninstalled cleanly → lock released `outcome=VERIFIED`, `next_queued_job_id=null`)
- **Process-Scoped Logcat (`pid=29858`, 126 lines, zero `logcat -c`):** `0` fatal exceptions, `0` ANRs, `0` `VerifyError`, `0` `SecurityException`

### On-Device Suite Breakdown (`15/15 PASS`, `422 ms` total)

| Test ID | Duration | Result | Measured Evidence |
| :--- | ---: | :---: | :--- |
| `T01_lifecycle_noisy_guard` | `4 ms` | **PASS** | `SoundCloudRuntime` Application+Activity hooks bound; `SoundCloudNoisyGuard` registered with `RECEIVER_NOT_EXPORTED` on API 35 |
| `T02_settings_prefs_backup_reset` | `1 ms` | **PASS** | Real Android `SharedPreferences` persisted; Master Pause verified; JSON backup/restore round-tripped 9 keys |
| `T03_settings_dialog_ui` | `216 ms` | **PASS** | `SoundCloudSettingsDialog` inflated, displayed, and dismissed cleanly in both Vietnamese and English; live screenshot inspected on 1220×2712 display (zero overlap/clipping) |
| `T04_sleep_timer_dial_engine` | `47 ms` | **PASS** | `SleepTimerDial` 512×512 Canvas render + `SleepTimerDialog` display (visually inspected) + `SleepTimerEngine` `start(15)` / `extend(5)` / `startEndOfTrack` / `stop` verified |
| `T05_liquid_glass_agsl` | `1 ms` | **PASS** | Compiled both AGSL `RuntimeShader` programs (`PILL_REFRACTION_DISPERSION_SHADER` + `INTERACTIVE_HIGHLIGHT_SHADER`) live on Adreno GPU (`libGLESv2_adreno.so` 0615.95) |
| `T06_dsp_soft_effects_benchmark` | `135 ms` | **PASS** | 14 presets + Float32/PCM16 verified; 200 × 1024-frame buffers @ 48 kHz stereo (`21.333 ms` real-time budget): **avg `0.532 ms`**, **P99 `0.678 ms`**, **max `0.729 ms`**, **`97.5%` CPU headroom**; `-12 dB` safe volume ceiling clamped peak to `0.244` (`<= 0.26`) |
| `T07_crossfade_curve` | `0 ms` | **PASS** | Cubic S-curve fade-in/out midpoints (`0.50`) and short-track bypass verified |
| `T08_foreground_guard` | `0 ms` | **PASS** | Android 15 `mediaPlayback` foreground service demotion detection verified on SDK 35 |
| `T09_listening_stats` | `1 ms` | **PASS** | Local `SharedPreferences` listening stats recorded 1 play (`25,000 ms`), top track lookup, and clean reset |
| `T10_widget_heart_bitmap` | `1 ms` | **PASS** | Real `Bitmap` color extraction contrast-fitted `#FF5500` → dark `#FFF5651D`, light `#FFB34A15`; monochrome grey returned `0` |
| `T11_stream_cache_fs` | `5 ms` | **PASS** | Real external `exocache` dir measured `12,288 B`, pruned 30-day stale `.exo` chunk, preserved fresh `.exo` chunk |
| `T12_url_cleaner_clipboard_intent` | `6 ms` | **PASS** | Live Android 15 `ClipboardManager` & `ACTION_SEND` `Intent` stripped `si`, `utm_source`, `fbclid` while preserving `in=artist/sets/album` |
| `T13_screen_comfort_dimmer` | `1 ms` | **PASS** | Live `Window` applied `FLAG_KEEP_SCREEN_ON` + `12%` ultra-low night brightness dimmer and cleanly cleared/restored |
| `T14_ui_helpers_labels` | `4 ms` | **PASS** | Verified `VietnameseLabels`, `SoundCloudI18n.foldForSearch`, `SoundCloudWaveformColor.recolour`, `SoundCloudPlayNext`, `SoundCloudStreamReposts`, `SoundCloudPlaybackSpeed.isRetimedTitle`, `filterImportBannerState`, `showPopupComments`, `shouldShareScreenshot`, `inboxPollSeconds`, `keepWifiAwake`, `imageProviderPackage`, `HomeMapper` |
| `T15_no_root_verification` | `0 ms` | **PASS** | Confirmed unprivileged UID `10304`, API `35`, ABI `arm64-v8a`, zero runtime/linker errors |

---

## 4. Honest Blocker Disclosure & How to Run Remaining Acceptance Steps

1. **Stock `com.soundcloud.android` APK Patching (`L7` — `BLOCKED`):**
   - **Cause:** No official `com.soundcloud.android` (`2026.12.03-release`) APK/APKM binary exists on this workstation or on device `49d8c506`.
   - **To complete once supplied:**
     ```powershell
     java -jar morphe-cli.jar patch -p patches/build/libs/patches-1.0.3.mpp -o soundcloud-patched.apk soundcloud-2026.12.03.apkm
     ```
2. **Unrooted Physical Device / Stock AVD Testing (`L8` — `BLOCKED`):**
   - **Cause:** No unrooted physical Android phone or Android Emulator AVD is available on this host.
   - **Mitigation already verified:** All production patches and extension classes contain zero root/privileged APIs (enforced statically by `SoundCloudExtensionSyncTest`) and executed cleanly on Android 15 under unprivileged app UID `10304` (`T15`).
