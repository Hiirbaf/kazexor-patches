# Third-Party Notices & Upstream Attributions (ChatGPT Suite)

KazeXor Patches is licensed under the **GNU General Public License v3.0** (`LICENSE`), complying with Morphe's Section 7c Project Name Restriction (`NOTICE`).

The ChatGPT patch suite (`extensions/chatgpt/` and `patches/src/main/kotlin/app/zaxor/patches/chatgpt/`) integrates, adapts, or draws research inspiration from the following **7 open-source GPL-3.0 projects**:

1. **`lokesh-sparrow/loki-patches`** (GPL-3.0)
   - *URL:* https://github.com/lokesh-sparrow/loki-patches
   - *Scope:* Shape-based ChatGPT Settings injection (`misc_section`/`data_controls`), Compose & Valdi ad/upgrade/follow-up hiding, SQLite conversation exporter schema, temporary chat default, telemetry URL redirection, external browser rewrite, plain-text copy, and GmsCore/MicroG-RE routing.
   - *Modifications:* Extended by KazeXor (2026-12-06) with bilingual VI/EN Settings Hub, Master Pause, 4 export formats (MD/HTML/JSON/TXT), bulk backup, offline search, code extractor, local analytics, live toggles, and register-safe hooks.

2. **`ineednotitle/Proteus-Patches`** (GPL-3.0)
   - *URL:* https://github.com/ineednotitle/Proteus-Patches
   - *Scope:* Play Core update/review blocking, Valdi `OAIAnalyticsEvent` & Bitdrift neutralization, two-layer install-source spoofing, `PackageInfo.CREATOR` signature spoofing, and starter prompt hiding.
   - *Modifications:* Extended by KazeXor (2026-12-06) for R8-obfuscated `1.2026.335` Play Core (`filterPlayCoreService`), `InvocationTargetException` unwrapping, `SigningInfo` spoofing, and `<init>`/`<clinit>` guards.

3. **`ch3thanhs/stylus`** (GPL-3.0)
   - *URL:* https://github.com/ch3thanhs/stylus
   - *Scope:* Custom UI & Monospace font injection across Jetpack Compose, Valdi, and Spaces WebView CSS with variable-axis & OpenType feature support.
   - *Modifications:* Extended by KazeXor (2026-12-06) for Morphe Patcher 2.7 with private-helper trampolines for 0-local / `>16`-register methods, null-deref guards, independent UI/Mono OpenType feature tracking, and live Settings gating.

4. **`Hashxxl/io.github.hashxxl.chatgptspeaker`** (GPL-3.0)
   - *URL:* https://github.com/Hashxxl/io.github.hashxxl.chatgptspeaker
   - *Scope:* ChatGPT Voice Mode `AudioManager` / `AudioAttributes` media speaker routing concept.
   - *Modifications:* Re-engineered by KazeXor (2026-12-06) as a pure non-root bytecode patch with Bluetooth/wired headphone detection.

5. **`Kydaix/Patches`** (GPL-3.0)
   - *URL:* https://github.com/Kydaix/Patches
   - *Scope:* Region, locale, telephony (`TelephonyManager`), and timezone spoofing techniques.
   - *Modifications:* Extended by KazeXor (2026-12-06) into live-configurable `SpoofRegionPatch` + `ChatGptRegionSpoof` with ISO country/timezone pickers and optional UI language preservation.

6. **`nguoimegame/ApkPatches`** (GPL-3.0)
   - *URL:* https://github.com/nguoimegame/ApkPatches
   - *Scope:* `SafeVibrator` crash-proof `android.os.Vibrator` wrapper, `LowerMinSdkVersion` Android 10/11 compatibility lowering, and `MicroG-RE` Play Services availability resolver.
   - *Modifications:* Extended by KazeXor (2026-12-06) across all 15 `Vibrator` APIs (including Android 13+ `VibrationAttributes`) with live Disable Haptics gating, validated `minSdkVersion` lowering, and MicroG-RE routing.

7. **`jkennethcarino/adobo`** (GPL-3.0)
   - *URL:* https://github.com/jkennethcarino/adobo
   - *Scope:* `PackageInfo.CREATOR` signing-certificate spoofing proxy technique.
   - *Modifications:* Extended by KazeXor (2026-12-06) with `InvocationTargetException` unwrapping, runtime package matching for cloned builds, and Android 9+ `SigningInfo` spoofing.

> **Excluded Source:** `D-moniakPatches` was explicitly rejected and zero code or logic from it was included due to unauthorized subscription/paywall bypass claims.
