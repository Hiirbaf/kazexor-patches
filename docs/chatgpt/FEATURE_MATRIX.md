# ChatGPT Feature Matrix & Runtime Toggle Architecture

## Bilingual In-App Settings Hub (`ChatGPT X0R`)
- **Entry Points:**
  1. Injected **ChatGPT X0R** card directly inside ChatGPT's native Settings screen (`misc_section` / `data_controls` hook).
  2. Dynamic Android Launcher Shortcut (`ShortcutManager` -> `MainActivity` with `zaxor-chatgpt://settings`, non-`BROWSABLE`, guarded by Biometric App Lock).
- **Controls:** Live `AUTO / VI / EN` switcher, diacritic-insensitive live search (hiding dividers cleanly), Master Pause (`ACTIVE / PAUSED` that suspends all live/restart effects while visually preserving saved switch states), Restart Banner, JSON Settings Backup/Restore, and local-only Diagnostic Logs.

## Feature Categories & Verification Scope

| Category | Features | Runtime Gating |
|---|---|---|
| **Declutter (8)** | Hide ads, Hide upgrade prompts, Hide follow-ups, Hide UI clutter & tooltips, Hide starter prompts, Hide sidebar extra sections, Hide chat & legal disclaimers, Block Play Core updates & reviews | 100% Live toggleable via `ChatGptSettings.isActive()` |
| **Chats & Productivity (7)** | 4-format Export + Bulk Backup + Local Search + Code Extractor + Local Analytics, Plain-Text / Clean-Citation Copy, External Browser, Clean Tracking URLs (`Clipboard` + `CustomTabsIntent.launchUrl`), Prompt Library (10 VI/EN + custom), Voice Media Speaker Routing, Developer Settings & Live Statsig Feature Flag Explorer | 100% Live toggleable (Dev Settings menu visibility refreshes on Settings reopen / restart) |
| **Privacy & Security (7)** | Remove telemetry & trackers (URL filter + manifest hardening + Valdi/Bitdrift no-op), Temporary chats by default, Screen capture protection (`FLAG_SECURE` block/allow on Activity & dialogs), Biometric / PIN app lock (fail-closed `KeyguardManager`), Opt-in Bypass SSL pinning (User CA + OkHttp `CertificatePinner`, keeping TLS hostname verification intact), Opt-in Remove Mic/Camera perms, Opt-in Remove Location/Contacts/Phone perms | 4 Live + 3 Patch-time opt-in |
| **Appearance & Display (11)** | AMOLED Dark Theme Studio (Pure Black / Midnight / Obsidian + lifted cards), Keep screen awake, Disable haptics + 15-API `SafeVibrator`, Force 120Hz+ refresh rate, Immersive fullscreen mode, In-app font scale (80–140%), Screen orientation control, Double-tap Back to exit (`finish()` + Android 12+ `moveTaskToBack()`), Opt-in Custom UI font, Opt-in Custom monospace font, Opt-in Custom app name | 6 Live + 3 Restart + 2 Patch-time |
| **System & Distribution (6)** | Spoof region/locale/timezone, Opt-in Clone package (`com.openai.chatgpt.zaxor`), Opt-in Lower `minSdkVersion` (Android 10/11), Opt-in GmsCore / MicroG-RE support, Opt-in Spoof app signature (`signatures` + Android 9+ `SigningInfo`, clone-compatible), Opt-in Spoof install source (DEX + Binder proxy) | 1 Restart + 5 Patch-time |
