# Non-Root Compatibility Audit & Verification Honesty Statement

## Mandatory Architectural Guarantee (Sections 3 & 20)
Every feature in the KazeXor ChatGPT patch suite (`40 / 40` patches, `21 / 21` Java extension classes) is engineered for **100% standard non-root Android installation and operation**:
- Standard APK installation via Morphe Manager / Android Package Installer (`base.apk` + splits, re-signed with user keystore).
- **Zero root dependencies:** No `su`, `Runtime.exec`, `ProcessBuilder`, Magisk, KernelSU, LSPosed, Xposed, Frida, `/data/data` cross-app traversal, SELinux bypasses, or privileged system permissions (`WRITE_SECURE_SETTINGS`, `SYSTEM_ALERT_WINDOW`, etc.).
- **Standard Android SDK APIs only:**
  - Storage: App-private `SharedPreferences` & `MediaStore.Downloads` (`Downloads/ChatGPT/`).
  - App Lock: Standard `KeyguardManager.createConfirmDeviceCredentialIntent()` (no root).
  - Window & Display: Standard `Window.addFlags`, `WindowManager.LayoutParams.preferredDisplayModeId`, `WindowInsetsController`, `Activity.setRequestedOrientation`.
  - Audio Routing: Standard `AudioManager` / `AudioAttributes` bytecode hook.
  - Fonts: Bundled APK `assets/zaxor/chatgpt/fonts/` via `Typeface.Builder(AssetManager, path)`.

## Verification Performed
1. **Independent Static Security & Non-Root Code Audit (`security-auditor` `87cb818f`):**
   - Audited all 21 Java files and 43 Kotlin files -> **PASS** (zero root, su, shell execution, Xposed/LSPosed, or privileged API calls in production code).
2. **Unprivileged App UID Runtime Proof on Physical Device (`49d8c506`):**
   - During live execution on Xiaomi 12T Pro (`Android 15 SDK 35`), `com.openai.chatgpt` ran strictly under a normal unprivileged Android application UID (`uid=10308 / u0_a308`), **never** granted KernelSU root privileges.
   - Root shell (`su`) was used **only** by the external test harness (`run_live_device_suite.py`) to inject SharedPreferences test fixtures between automated phases while immediately restoring exact `u0_a308` file ownership (`chown $UID:$GID`).

## Explicit Verification Limitation (Honest Disclosure — Section 29)
- **Available Host Test Hardware:** Only one physical Android device (`49d8c506`, Xiaomi 12T Pro, KernelSU-rooted) was connected to the development host, and no Android Emulator (`emulator.exe`) or Android SDK `system-images` were installed on the host.
- **Missing Verification:** Execution on a **genuinely non-rooted physical Android device** or a **clean non-root Android Emulator (AVD)** has **NOT** been performed yet.
- **Release Gate Classification:** Per Section 29 (*"Rooted-device testing alone does not prove non-root compatibility; verify using a genuine non-root environment before declaring stable release acceptance. If that is unavailable, mark the release as not fully verified and record the missing tests."*), this release is accurately marked as **STATICALLY & UNPRIVILEGED-UID VERIFIED — PENDING GENUINE NON-ROOT DEVICE/EMULATOR SIGN-OFF** rather than falsely claiming non-root physical-device verification.
