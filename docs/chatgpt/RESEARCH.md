# ChatGPT (`com.openai.chatgpt`) Upstream Ecosystem & Reverse-Engineering Research

## Target Application Baseline
- **Package ID:** `com.openai.chatgpt`
- **Target Version Verified:** `1.2026.335` (`versionCode=2633508`, `minSdk=32`, `targetSdk=37`, `arm64-v8a` 4-split bundle)
- **Stock Base APK SHA-256:** `1a5b19678a70142a2a7a4a06f1071e47f7544e569acdb2ca42dcb28046f4447e`
- **DEX Footprint:** 10 original DEX files (`98,280` classes) combining Jetpack Compose (KMP Design System), Snap Valdi UI runtime, Play Core (R8-obfuscated), Statsig Client, and local SQLite conversation cache (`files/sessions/*/databases/*_conversations.db`).

## Researched Upstream Repositories (8 Evaluated: 7 Integrated, 1 Rejected)

| # | Repository | License | Key Innovations Evaluated | Integration Decision |
|---|---|---|---|---|
| 1 | [`lokesh-sparrow/loki-patches`](https://github.com/lokesh-sparrow/loki-patches) | GPL-3.0 | Shape-based Settings injection (`misc_section`/`data_controls`), Compose & Valdi ad/upgrade/follow-up hiding, SQLite chat export, temporary chats by default, telemetry URL redirection, external browser, plain-text copy, GmsCore/MicroG-RE support | **INTEGRATED & UPGRADED** — expanded to bilingual VI/EN Settings hub, 4 export formats (MD/HTML/JSON/TXT) + bulk backup + local search + code block extractor + chat analytics, live toggles + Master Pause, and register-safe hooks. |
| 2 | [`ineednotitle/Proteus-Patches`](https://github.com/ineednotitle/Proteus-Patches) | GPL-3.0 | Play Core update/review blocking, Valdi `OAIAnalyticsEvent` & Bitdrift session replay neutralization, two-layer Play Store install-source spoofing, `PackageInfo.CREATOR` signature spoofing, home starter prompt hiding | **INTEGRATED & UPGRADED** — adapted Play Core hooks to R8-obfuscated `1.2026.335` (`requestUpdateInfo(%s)`, `requestInAppReview (%s)`, `confirmation_intent`) using zero-temp-register `filterPlayCoreService`, hardened `Proxy` exception unwrapping & `SigningInfo` spoofing. |
| 3 | [`ch3thanhs/stylus`](https://github.com/ch3thanhs/stylus) | GPL-3.0 | Custom UI & Monospace font injection across Jetpack Compose (`Typeface`), Valdi (`ElementFont`), and Spaces WebView CSS with variable-axis (`wght`/`ital`) & OpenType feature support | **INTEGRATED & UPGRADED** — ported to Morphe Patcher 2.7, added private-helper trampoline for 0-local forwarding wrappers (`Ljyv0;->k`) and `>16` register methods, null-deref guards, independent UI/Mono OpenType feature map, and live Settings gating. |
| 4 | [`Hashxxl/io.github.hashxxl.chatgptspeaker`](https://github.com/Hashxxl/io.github.hashxxl.chatgptspeaker) | GPL-3.0 | Voice Mode `AudioManager` / `AudioAttributes` routing to force media speaker instead of quiet earpiece/VoIP stream | **INTEGRATED & UPGRADED** — implemented as pure non-root bytecode patch (no Xposed/LSPosed needed) with optional Bluetooth/wired headphone respect. |
| 5 | [`Kydaix/Patches`](https://github.com/Kydaix/Patches) | GPL-3.0 | ChatGPT Voice Mode audio routing patterns | **REFERENCED** — cross-checked against `VoiceMediaSpeakerPatch.kt` for `AudioTrack`/`AudioAttributes` compatibility. |
| 6 | [`nguoimegame/ApkPatches`](https://github.com/nguoimegame/ApkPatches) | GPL-3.0 | `SafeVibrator` crash-proof `android.os.Vibrator` wrapper for tablets & custom ROMs | **INTEGRATED & UPGRADED** — expanded to all 15 `Vibrator` APIs (including Android 13+ `VibrationAttributes` overload) + live Disable Haptics switch. |
| 7 | [`jkennethcarino/adobo`](https://github.com/jkennethcarino/adobo) | GPL-3.0 | `PackageInfo.CREATOR` certificate spoofing technique | **INTEGRATED & UPGRADED** — combined with Proteus signature spoof, `ClonePackagePatch` runtime-package matching, and Android 9+ `SigningInfo` reflection. |
| 8 | `D-moniakPatches` | Unknown / Paywall bypass | Server-side Plus/subscription unlock claims | **REJECTED / EXCLUDED** — violates project safety & authorization rules (never bypass paid subscriptions, server-side paywalls, or DRM). |

## Original KazeXor Engineering Additions Beyond All Upstream Projects
1. **AMOLED Dark Theme Studio (`AmoledDarkThemePatch.kt`)**: Structural R8 discovery of Compose `ThemeColors` factory (`Dark`/`DarkHighContrast` enum + `0xFF212121`/`0xFF0D0D0D` wide color literals -> `Lr1e0;->C(Lq9r;)Lher;`) with 3 live/restart presets (`Pure Black #000000`, `Midnight Navy #050914`, `Obsidian #0A0A0D`), lifted card toggle, window/system-bar coloring, and Light-mode preservation.
2. **Developer Settings & Live Statsig Feature Flag Explorer (`DeveloperSettingsPatch.kt` + `ChatGptStatsig.java`)**: Unlocks ChatGPT's hidden `debug_section` (`experiment_overrides` + developer settings) and wraps `StatsigClient.checkGate` via a private trampoline to observe live gates and apply local boolean overrides.
3. **Biometric / PIN App Lock (`BiometricLockPatch.kt` + `ChatGptAppLock.java` + `ChatGptLockActivity.java`)**: Pure non-root `KeyguardManager` credential guard with configurable relock timeout, `FLAG_SECURE` scrim, fail-closed error handling, and non-exported Settings Activity hardening.
4. **Power Tools inside Bilingual (VI/EN) Settings Hub (`ChatGptSettingsDialog.java`, `ChatGptExporter.java`, `ChatGptPrompts.java`)**:
   - Prompt Library (10 built-in VI/EN templates + custom CRUD)
   - Offline diacritic-insensitive Local Chat Search (background thread)
   - 4-Format Export (`.md`, CSP-hardened `.html`, `.json`, `.txt`) + Bulk Backup (with plaintext confirmation & single-handle SQLite reuse)
   - Fenced Code Block Extractor
   - Offline Local Chat Analytics (chats, messages, words, est. tokens, DB size)
   - Portable JSON Settings Backup / Restore + Master Pause (preserving saved switch states)
5. **Ergonomics, Display & Privacy Expansion**:
   - Force High Refresh Rate (`120Hz+`), Immersive Fullscreen Reading Mode, In-App Font Scale (`80%–140%`), Screen Orientation Control (`auto`/`portrait`/`landscape`/`system`), Double-Tap Back to Exit (`finish()` + Android 12+ `moveTaskToBack()`), Keep Screen Awake, Screen Capture Protection (`FLAG_SECURE` block/allow across Activity + dialogs), Spoof Region & Locale + TimeZone, Clean Tracking URLs (clipboard + `CustomTabsIntent.launchUrl`), Hide Sidebar Extra Sections, Hide Chat & Legal Disclaimers, Lower `minSdkVersion` (Android 10/11), Strip Mic/Camera & Location/Contacts/Phone permissions, Custom App Name, and Clone Package.
