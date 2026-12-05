# ChatGPT Compatibility & Limitations

## Supported Targets
- **Primary Verified Version:** `com.openai.chatgpt` `1.2026.335` (`versionCode=2633508`), `arm64-v8a` split bundle (`base.apk` + `split_config.arm64_v8a.apk` + locale/dpi splits).
- **Declared Compatible Versions:** `1.2026.335`, `1.2026.328` (shape-based R8 resolution designed to survive adjacent minor builds).
- **Android API Support:**
  - Stock APK `minSdkVersion`: `32` (Android 12L)
  - With opt-in **Lower minSdkVersion** patch: `29` (Android 10), `30` (Android 11), or `31` (Android 12).
  - Extension Java compilation target: Android API `26+` (with guarded runtime checks for API 28 `SigningInfo`, API 29 `MediaStore.Downloads`, API 30 `WindowInsetsController` / `InstallSourceInfo`, API 33 `ClipDescription.EXTRA_IS_SENSITIVE` & `VibrationAttributes`).

## Patch Interaction Notes
- **`Clone package` + `Custom app name`:** When both are selected, `Clone package` only writes `android:label` if it is still the stock default (`@string/app_name` / `ChatGPT`), so `Custom app name` takes deterministic precedence.
- **`Clone package` + `Spoof app signature`:** `ChatGptSignatureSpoof` matches against both the original package and runtime `Context.getPackageName()`, so signature spoofing continues working inside cloned packages.
- **`Spoof app signature` vs Play Integrity:** Spoofs client-side `PackageManager` / `PackageInfo` checks (`signatures` + `signingInfo`). It does **not** bypass Google Play Integrity hardware attestation or server-side checks.
- **`GmsCore support`:** Redirects Play Services & FCM to `app.revanced.android.gms` (MicroG-RE) while preserving `chimera`/`dynamite` for ML Kit. Use email/password login if Play Integrity rejects Google Sign-In on MicroG devices.
- **`Biometric / PIN app lock`:** Relies on Android's standard `KeyguardManager` device credentials. If the device has **no system screen lock** configured (`km.isDeviceSecure() == false`), the lock screen does not block access (graceful no-lock behavior). When a screen lock is set and credential launch fails unexpectedly, `ChatGptLockActivity` **fails closed** (moves task to background).
- **Unauthenticated Device Test Boundary:** Real-device testing on `49d8c506` verified cold/warm launches, Settings hub, window flags, 120Hz, immersive mode, landscape rotation, AMOLED Compose palette remapping, Statsig live gate observation, security guards, All-ON combo stability, and opt-in build installation without signing into a personal OpenAI account. Authenticated-only UI flows (such as in-chat ⋮ Export menu click on a logged-in conversation, Voice Mode live call, and signed-in feed ad cards) were verified via bytecode hook resolution, JVM unit tests, and non-crash runtime loading, and are honestly marked as such in `TEST_MATRIX.md`.
