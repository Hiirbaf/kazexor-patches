# CapCut X0R (`com.lemon.lvoverseas`) — Non-Root Compatibility & Android 7–18 Guarantees

- **Supported Android Range:** Android 7.0 (API 24) through Android 18 (API 37+ preview), compiled and verified against **AnimalSniffer Android API 26** (`0` violations) with API-guarded call paths (`Api30ExitReasons`, API 29 `ThermalStatus`, API 33 `RECEIVER_NOT_EXPORTED`, API 33+ `OnBackInvokedCallback`, API 35/36 edge-to-edge `WindowInsets`).
- **APK Target Metadata (`20.5.0`):** `versionCode = 20501600`, `minSdkVersion = 23`, `targetSdkVersion = 36`, `compileSdkVersion = 36`, 16 KB page-size compliant native libraries preserved intact.
- **Zero Root / Zero Forbidden Permissions:**
  - Zero Magisk / KernelSU / Xposed / LSPosed / `su` dependencies.
  - Zero `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, `MANAGE_EXTERNAL_STORAGE`, or `REQUEST_INSTALL_PACKAGES` permissions added.
  - All overlays (Floating X0R pill, Framing Safe-Zone Grid, OLED Night Dimmer, AppLock veil) render strictly inside the app's own `Window` / `DecorView`.
- **Native Protection Safety (`libluster.so`):**
  - `CapCutHookEngine.isPatchableBytecode()` strictly skips every `AccessFlags.NATIVE` method and avoids R8 single-letter method names, ensuring 100% safe DEX verification and zero JNI registration breakage.
- **Side-by-Side Coexistence:**
  - Optional `Change package name (Side-by-side install)` rewrites `com.lemon.lvoverseas` → `com.lemon.lvoverseas.x0r` cleanly so users can run CapCut X0R alongside official stock CapCut without losing drafts or Play Store installs.
- **Pure Non-Root Certificate Restoration & Clone Scoping (GitHub Issues #23 & #25):**
  - Re-signed non-root CapCut `20.5.0` builds trigger Java `PackageManager`/`SigningInfo` & `AppSignUtils.getSignature` checks and `image_lynx_global_unsafe_pkg_modal` deep links.
  - `Restore signing certificate` (`capcutRestoreSigningCertificatePatch`) + `Scope clone deep links` (`capcutScopeCloneDeeplinksPatch`) restore the official ByteDance certificate bytes strictly at the Java `PackageManager`/`AppSignUtils` boundary (mirroring Google Maps/Photos `RestoreCertificate`), while leaving `libluster.so`, `CrackingInterceptor`, `com.pgl.ssdk`, Pro/VIP entitlements, watermarks, and Play Billing 100% untouched.
- **Effects & Filters WAF Loading Fix (GitHub Issue #24):**
  - `Fix Effects & Filters loading` (`capcutFixEffectsFiltersLoadingPatch`) normalizes `EffectManager` platform/device metadata (`platform="windows"`, `device_id="0"`), hooks Helios `ValidDomainManager.d`, and pairs with hardened `Allow functional CapCut hosts` across 14 official CDN domains with strict telemetry exclusions.
