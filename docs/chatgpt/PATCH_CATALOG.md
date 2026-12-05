# ChatGPT Patch Catalog (40 Morphe Patches)

All 40 patches live in `patches/src/main/kotlin/app/zaxor/patches/chatgpt/` and target `com.openai.chatgpt` (`1.2026.335`, compatible with `1.2026.328`+). All 40 patches passed real-APK patching on stock `com.openai.chatgpt 1.2026.335` (`base.apk`, 98,280 classes).

## Summary Counts
- **Total Patches:** `40` (`28` default-ON, `12` opt-in default-OFF)
- **Feature Registry IDs:** `39` (1:1 contract-verified between `ChatGptFeatureId.kt` and `ChatGptPatchFeature.java` by `ChatGptExtensionSyncTest.kt`)
- **Non-Root Compatibility:** `40 / 40` (zero root, Magisk, KernelSU, LSPosed, or Xposed runtime dependencies)

## Complete Patch List

| # | Patch Name | Category | Default | Toggle Mode | Options |
|---|---|---|---|---|---|
| 1 | **Settings menu** | Settings | ON | Base hub | `defaultLanguage` (`auto`/`vi`/`en`) |
| 2 | **Hide ads** | Declutter | ON | Live (ON) | — |
| 3 | **Hide upgrade prompts** | Declutter | ON | Live (ON) | — |
| 4 | **Hide follow-up suggestions** | Declutter | ON | Live (OFF) | — |
| 5 | **Hide UI clutter & tooltips** | Declutter | ON | Live (OFF) | — |
| 6 | **Hide starter prompts** | Declutter | ON | Live (OFF) | — |
| 7 | **Hide sidebar extra sections** | Declutter | ON | Live (OFF) | — |
| 8 | **Hide chat & legal disclaimers** | Declutter | ON | Live (OFF) | — |
| 9 | **Block in-app update & review prompts** | Declutter | ON | Live (ON) | — |
| 10 | **Export chats (MD / HTML / JSON / TXT & Bulk)** | Chats | ON | Live (ON) | `defaultExportFormat`, `shareAfterExport` |
| 11 | **Copy answers as plain text** | Chats | ON | Live (OFF) | `copyMode` |
| 12 | **Open links in external browser** | Chats | ON | Live (OFF) | — |
| 13 | **Clean tracking URLs** | Chats | ON | Live (ON) | — |
| 14 | **Prompt library & quick templates** | Chats | ON | Live (ON) | — |
| 15 | **Voice media speaker routing** | Chats | ON | Live (OFF) | `respectExternalAudio` |
| 16 | **Developer settings & Feature Flag Explorer** | Chats | ON | Live/Restart (OFF) | — |
| 17 | **Remove telemetry & trackers** | Privacy | ON | Live (ON) | — |
| 18 | **Temporary chats by default** | Privacy | ON | Live (OFF) | — |
| 19 | **Screen capture protection** | Privacy | ON | Live (OFF) | `screenCaptureMode` (`block`/`allow`) |
| 20 | **Biometric / PIN app lock** | Privacy | ON | Live (OFF) | `lockTimeoutSec` |
| 21 | **Spoof region & locale** | Settings | ON | Restart (OFF) | `countryCode`, `keepLanguage`, `timeZone` |
| 22 | **Keep screen awake** | Appearance | ON | Live (OFF) | — |
| 23 | **Disable haptic feedback & SafeVibrator** | Appearance | ON | Live (OFF) | — |
| 24 | **Force high refresh rate (120Hz+)** | Appearance | ON | Live (OFF) | — |
| 25 | **Immersive fullscreen mode** | Appearance | ON | Live (OFF) | — |
| 26 | **In-app font scale** | Appearance | ON | Restart (OFF) | `fontScalePercent` (`80..140`) |
| 27 | **Screen orientation control** | Appearance | ON | Live (OFF) | `orientationMode` |
| 28 | **Double-tap Back to exit** | Appearance | ON | Live (OFF) | — |
| 29 | **AMOLED dark theme** | Appearance | Opt-in | Restart (ON when patched) | `amoledPreset`, `amoledElevated` |
| 30 | **Custom font** | Appearance | Opt-in | Restart | `customFontFile`, `fontFeatures` |
| 31 | **Custom monospace font** | Appearance | Opt-in | Restart | `customMonospaceFontFile`, `monospaceFontFeatures` |
| 32 | **Custom app name** | Appearance | Opt-in | Patch-time | `appName` |
| 33 | **Clone package** | Appearance | Opt-in | Patch-time | `packageName`, `appName` |
| 34 | **Lower minSdkVersion (Android 10/11)** | Settings | Opt-in | Patch-time | `targetMinSdk` (`29`/`30`/`31`) |
| 35 | **GmsCore support** | Settings | Opt-in | Patch-time | `signatureSha1` |
| 36 | **Spoof app signature** | Settings | Opt-in | Patch-time | `certificateBase64` |
| 37 | **Spoof install source** | Settings | Opt-in | Patch-time | `installerPackageName` |
| 38 | **Bypass SSL pinning** | Privacy | Opt-in | Patch-time | — |
| 39 | **Remove microphone & camera permissions** | Privacy | Opt-in | Patch-time | — |
| 40 | **Remove location, contacts & phone permissions** | Privacy | Opt-in | Patch-time | — |
