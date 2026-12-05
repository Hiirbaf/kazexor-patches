# SoundCloud Patch Suite — Comprehensive Test Matrix

> Target package: `com.soundcloud.android` (`2026.12.03-release`, `2026.11.20-release`, `2026.11.02-release`, experimental fallback)  
> Extension module: `:extensions:soundcloud` → `extensions/soundcloud.mpe`  
> Patch bundle: `:patches` → `patches-1.0.3.mpp` (33 SoundCloud patches: 27 default ON, 6 opt-in OFF)

---

## 1. Verification Layers

| Layer ID | Layer Name | Tool / Environment | Scope |
| :---: | :--- | :--- | :--- |
| **L1** | Extension JVM Unit Tests | `./gradlew :extensions:soundcloud:test` (JUnit 4) | DSP engine (14 presets, Float32, mono, balance, width, `-12 dB` ceiling), Settings backup/restore & Master Pause, URL cleaner, crossfade, foreground guard, listening stats, widget heart contrast, stream cache limits, Play Next FIFO, Sleep Timer math/controller, Vietnamese labels, Android Auto mapper, repost filter |
| **L2** | Patch Contract & Static Compliance Audit | `./gradlew :patches:test` (`SoundCloudExtensionSyncTest`, JUnit 5) | 33 unique patch names, defaults, SHA-256 package signature, 1:1 sync across Kotlin `SoundCloudFeatureId` ↔ Java `SoundCloudPatchFeature` ↔ `markSoundCloudFeatureApplied`, zero root/su/Magisk/LSPosed tokens, zero DRM/Go/paywall/SSL-pinning/DataDome/ripping tokens, DEX bridge signature integrity |
| **L3** | Android API 26 Desugaring & Compatibility Gate | `./gradlew :patches:buildAndroid :patches:checkAndroidApi :patches:generatePatchesList` | D8 desugaring + AnimalSniffer Android API 26 signature verification across all patches & extensions + `patches-list.json` schema validation |
| **L4** | Morphe CLI Patch Bundle Verification | `java -jar morphe-desktop-2.6.3-all.jar list-patches --patches patches-1.0.3.mpp -f com.soundcloud.android -o -p -v` | Real Morphe Patcher runtime loading of all 33 SoundCloud patches, options, defaults, and compatibility metadata |
| **L5** | Shared-Device Coordinator Concurrency Suite | `python -m unittest discover -s tools/device-coordinator -p "test_*.py" -v` | Host-wide Windows named mutex, strict per-serial FIFO ordering, simultaneous multi-thread contention, live-vs-dead PID crash recovery, disruptive ADB blocking (`kill-server`, `logcat -c`) |
| **L6** | Android 15 Physical Device Runtime Harness (Non-Root App UID) | Xiaomi 12T Pro (`22081212G`, `49d8c506`, Android 15 / SDK 35, `arm64-v8a`) via `zaxor_device_coordinator.py` | 15 live on-device runtime tests (`T01`–`T15`) executing compiled `:extensions:soundcloud` DEX classes under unprivileged app UID (`>= 10000`, zero root requested), including GPU AGSL shader compilation, ARM64 ART DSP benchmark, live Settings & Sleep Timer UI rendering, filesystem `exocache`, `ClipboardManager`, `Window` dimmer, and process-scoped Logcat audit |
| **L7** | End-to-End Stock APK Bytecode Patching & Launch | `morphe-cli patch` + install/launch patched `com.soundcloud.android` | Requires user-supplied official `com.soundcloud.android` (`2026.12.03-release`) APK/APKM binary (currently **BLOCKED** — not present on workstation or device) |
| **L8** | Unrooted Physical Device / Stock AVD Confirmation | Unrooted Android phone or Android Emulator AVD | Requires unrooted hardware or installed Android Emulator binary (currently **BLOCKED** — only rooted Xiaomi 12T Pro connected; verified under unprivileged non-root UID `10304` + static zero-root enforcement) |

---

## 2. Per-Patch Verification Matrix (All 33 Patches)

| # | Patch Name | Category | Default | Runtime Mode | Covered Layers | Stock APK E2E (L7) |
| :-: | :--- | :--- | :-: | :--- | :--- | :---: |
| 1 | `Settings menu` | Settings | ON | Base hub | L1, L2, L3, L4, L6 (`T01`, `T02`, `T03`, `T15`) | BLOCKED (no stock APK) |
| 2 | `Software EQ & Audio Studio` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T06`) | BLOCKED (no stock APK) |
| 3 | `Playback speed & pitch` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T02`, `T14`) | BLOCKED (no stock APK) |
| 4 | `Sleep timer in track menu` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T04`) | BLOCKED (no stock APK) |
| 5 | `Smooth track crossfade` | Playback & Audio | ON | Live (off in Settings) | L1, L2, L3, L4, L6 (`T07`) | BLOCKED (no stock APK) |
| 6 | `Play along with other apps` | Playback & Audio | ON | Live (off in Settings) | L2, L3, L4, L6 (`T02`, `T15`) | BLOCKED (no stock APK) |
| 7 | `Auto-pause on headset disconnect` | Playback & Audio | ON | Live | L2, L3, L4, L6 (`T01`) | BLOCKED (no stock APK) |
| 8 | `Home & Up Next in Android Auto` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 9 | `Stream cache control` | Playback & Audio | ON | Restart | L1, L2, L3, L4, L6 (`T11`) | BLOCKED (no stock APK) |
| 10 | `Fix 'Play next' queue order` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 11 | `Hide pop-up player comments` | Playback & Audio | ON | Live | L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 12 | `Fix notification cover artwork` | Playback & Audio | ON | Live | L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 13 | `Fix Android 14+ background playback` | Playback & Audio | ON | Live | L1, L2, L3, L4, L6 (`T08`) | BLOCKED (no stock APK) |
| 14 | `Vietnamese language & UI labels` | Interface & Themes | ON | Live + Resources | L1, L2, L3, L4, L6 (`T03`, `T14`) | BLOCKED (no stock APK) |
| 15 | `Liquid Glass tab bar & mini-player` | Interface & Themes | OFF (opt-in) | Restart | L2, L3, L4, L6 (`T05` AGSL GPU) | BLOCKED (no stock APK) |
| 16 | `AMOLED true black dark theme` | Interface & Themes | ON | Restart + Resources | L2, L3, L4, L6 (`T02`, `T15`) | BLOCKED (no stock APK) |
| 17 | `Material You dynamic theme` | Interface & Themes | OFF (opt-in) | Patch-time Resources | L2, L3, L4 | BLOCKED (no stock APK) |
| 18 | `Custom waveform accent color` | Interface & Themes | ON | Live (off in Settings) | L1, L2, L3, L4, L6 (`T02`, `T14`) | BLOCKED (no stock APK) |
| 19 | `Whole square cover in player` | Interface & Themes | ON | Restart | L2, L3, L4, L6 (`T02`, `T15`) | BLOCKED (no stock APK) |
| 20 | `Customize bottom bar & start tab` | Interface & Themes | ON | Restart | L2, L3, L4, L6 (`T02`, `T15`) | BLOCKED (no stock APK) |
| 21 | `Hide reposts in Feed` | Interface & Themes | ON | Live (off in Settings) | L1, L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 22 | `Hide Cast button` | Interface & Themes | OFF (opt-in) | Live | L2, L3, L4, L6 (`T02`) | BLOCKED (no stock APK) |
| 23 | `Hide Message / Inbox icon` | Interface & Themes | OFF (opt-in) | Live | L2, L3, L4, L6 (`T02`) | BLOCKED (no stock APK) |
| 24 | `120Hz Smooth UI & Top Fans` | Interface & Themes | ON | Live | L2, L3, L4, L6 (`T02`, `T15`) | BLOCKED (no stock APK) |
| 25 | `Hide library import banner` | Interface & Themes | ON | Live | L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 26 | `Dynamic cover-tinted widget heart` | Widgets, Privacy & System | ON | Live | L1, L2, L3, L4, L6 (`T10`) | BLOCKED (no stock APK) |
| 27 | `Local listening statistics` | Widgets, Privacy & System | ON | Live | L1, L2, L3, L4, L6 (`T09`) | BLOCKED (no stock APK) |
| 28 | `Clean shared tracking URLs` | Widgets, Privacy & System | ON | Live | L1, L2, L3, L4, L6 (`T12`) | BLOCKED (no stock APK) |
| 29 | `Disable screenshot share sheet` | Widgets, Privacy & System | ON | Live | L2, L3, L4, L6 (`T14`) | BLOCKED (no stock APK) |
| 30 | `Battery optimization (polling & Wi-Fi lock)` | Widgets, Privacy & System | ON | Live | L1, L2, L3, L4, L6 (`T02`, `T14`) | BLOCKED (no stock APK) |
| 31 | `Keep screen awake & Night dimmer` | Widgets, Privacy & System | ON | Live (off in Settings) | L1, L2, L3, L4, L6 (`T13`) | BLOCKED (no stock APK) |
| 32 | `Custom app name` | Widgets, Privacy & System | OFF (opt-in) | Patch-time Manifest | L2, L3, L4 | BLOCKED (no stock APK) |
| 33 | `Lower minimum Android version` | Widgets, Privacy & System | OFF (opt-in) | Patch-time Manifest | L2, L3, L4 | BLOCKED (no stock APK) |

---

## 3. Strictly Excluded Out-of-Scope Categories (Enforced by `SoundCloudExtensionSyncTest`)

Every build automatically fails if any forbidden token or mechanism enters `extensions/soundcloud/` or `patches/.../soundcloud/`:
- Zero SoundCloud Go / Go+ / Premium entitlement spoofing or ad / paywall / upsell bypass.
- Zero 10-device licensing limit bypass (`deviceLimit`, `OfflineSync`, etc.).
- Zero Widevine DRM hooking (`ShortLivedLicenseRepository`, `Widevine`, `MediaDrm`).
- Zero external audio downloading / ripping (`Seal`, `YTDLnis`, `Cobalt`, `ExternalDownload`).
- Zero SSL pinning bypass (`CertificatePinner`, `HostnameVerifier`, `TrustManager`).
- Zero DataDome anti-bot suppression or privacy consent bypass.
- Zero root / `su` / Magisk / KernelSU / LSPosed / Xposed / ADB runtime dependency.
