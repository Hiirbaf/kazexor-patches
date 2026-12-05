# Non-Root Production Compatibility Audit (`com.soundcloud.android`)

## Production Runtime Invariant

Every single patch and runtime helper in the **Zaxor SoundCloud** suite (33 patches: 1 base Settings Hub + 32 feature patches) operates strictly inside the standard Android application sandbox (API 26–35+).

**Zero production dependencies on:**
- Root access (`su`, `/system/bin/su`, `Runtime.getRuntime().exec`)
- Magisk, KernelSU, APatch, LSPosed, Xposed, or external hooking frameworks
- Privileged helper apps, system partition changes, disabled SELinux, or active ADB

## Automated Static Audit Enforcement

`SoundCloudExtensionSyncTest.kt` automatically scans every `.java` file in `extensions/soundcloud/src/main/java` and every `.kt` file in `patches/src/main/kotlin/app/zaxor/patches/soundcloud` on every `:patches:test` run and fails the build if any forbidden root or security-bypass token appears (`su -c`, `/system/bin/su`, `Runtime.getRuntime().exec`, `CertificatePinner`, `HostnameVerifier`, `co.datadome.sdk`, `ShortLivedLicenseRepository`, `UserConsumerPlan`, `DeviceManagement`, `SimplePaywallActivity`, `AdPlacementConfiguration`, `ExternalDownloadMenuItem`, `isGoFeatureEnabled`, `enable_soundcloud_go`, `bypass_ssl_pinning`).

## Android API Level & Permission Footprint

- **Minimum Extension API**: Android 8.0 (API 26), verified via `AnimalSniffer` (`:patches:checkAndroidApi`) on D8-desugared bytecode.
- **No additional dangerous Android permissions added** to `AndroidManifest.xml`.
- **Android 13+ (API 33+) BroadcastReceiver safety**: `SoundCloudNoisyGuard` passes `Context.RECEIVER_NOT_EXPORTED` on API 33+.
- **Android 13+ (API 33+) AGSL Shaders**: `LiquidGlassTabBar` gates `RuntimeShader` / `RenderEffect` behind API checks with clean fallback on older versions.
- **Android 14–17 Foreground Service resilience**: `SoundCloudForegroundGuard` uses public `Service.getForegroundServiceType()` (API 29+) to keep standard `mediaPlayback` playback active without requiring root or special exemptions.

## Verification Environment & Limitations

- **Rooted Development Device**: Xiaomi 12T Pro (`22081212G`, serial `49d8c506`, Android 15 / SDK 35, `arm64-v8a`, KernelSU) — used for runtime harness execution under standard unprivileged app UID (`u0_a*`, no root requested by app process).
- **Non-Root Hardware / Emulator Status**: No Android AVD emulator (`emulator.exe` not installed on workstation) and no separate unrooted physical device were attached during this session; furthermore, an official stock `com.soundcloud.android` `.apk`/`.apkm` binary was not present on local disk or installed on the connected phone. Accordingly:
  - Extension bytecode, DSP processing, UI dialogs, settings persistence, Android API 26 compatibility, Morphe CLI patch loading, and non-root sandbox execution are **VERIFIED**.
  - End-to-end patched `com.soundcloud.android` APK installation on a genuinely unrooted physical device remains **BLOCKED** pending supply of an authorized stock `com.soundcloud.android` (`2026.12.03-release`) APK/APKM and a non-root test device or emulator.
