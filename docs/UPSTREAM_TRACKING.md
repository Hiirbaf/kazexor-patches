# Global Upstream Ecosystem Synchronization & Tracking (`UPSTREAM_TRACKING.md`)

> **Synchronization Audit Date:** `2026-12-08 (UTC+7)`  
> **Scope:** 26 GitHub upstream repositories + GitLab (`johninnld/nl-morphe-patches`) + ReVanced (`ReVanced/revanced-patches`, checked & observed HTTP `451` DMCA takedown notice).  
> **License Rule:** Only GPL-3.0 / Apache-2.0 / MIT-compatible code is adopted with full attribution in [`NOTICE`](../NOTICE) and per-app `THIRD_PARTY_NOTICES.md`. Unlicensed (`null`) repositories and DRM/paywall/ad-bypass/root-bypass patches are strictly excluded.

---

## 1. Core Toolchain & MicroG Ecosystem

| Repository | Audited HEAD SHA (UTC Date) | Latest Upstream Milestone | Disposition in KazeXor Patches |
|---|---|---|---|
| `MorpheApp/morphe-patches` | `49488bb3` (`2026-12-05`) | Core Morphe patch library & issue workflow | **MONITORED** — core patcher contracts aligned |
| `MorpheApp/morphe-patcher` | `b3ec1e59` (`2026-12-03`) | `v2.8.2` release | **ALIGNED** — repo builds cleanly on Morphe Patcher toolchain |
| `MorpheApp/morphe-cli` | `6ad87ef1` (`2026-12-03`) | `v2.6.3` release | **ACTIVE** — all APKs locally built & validated via `morphe-desktop-2.6.3-all.jar --validate` |
| `MorpheApp/MicroG-RE` | `61a31027` (`2026-12-07`) | `v7.5.0` release, PR `#375` (Android 17 read-only `System.load()`), Issue `#397` (OAuth regression note) | **SYNCED** — Maps & Zalo `MicroG.java`/`ZaloMicroGSupport.java` include exact MicroG-RE `7.5.0` account-privacy guidance (Issue `#9`); `portfolio_quality_gate.py` guards `System.load()` for Android 17 |
| `ReVanced/revanced-patches` | HTTP `451` (`2026-12-08`) | Repository unavailable for legal reasons (DMCA) | **NOT AVAILABLE** — audited honestly; zero dependency on unavailable upstream |

---

## 2. Per-Application Community Patch Providers Audited

| App Domain | Repository | Audited HEAD SHA (UTC Date) | Key Upstream Activity | Disposition & Integration Action |
|---|---|---|---|---|
| **Chess.com** | `ImNoammm/Noams-Morphe-Patches` | `5803bc42` (`2026-12-03`) | `v1.6.1`: Chess.com `4.10.29+` Game Review `isSeenMaskTwin` constructor filter + daily-game fair-play guard | **PORTED & TESTED** — ported `isSeenMaskTwin(...)` into `AppTypes.primaryCtor(...)` (verified by `ChessCompatAndUpstreamTest`); daily-game `AnalysisSelfEnginelessActivity` was already absent from our post-game-only `SCREENS` allowlist |
| **Locket Widget** | `RyuuseiAkira/locket-patches` | `c99cea49` (`2026-12-07`) | `v1.5.0` bundle release | **SYNCHRONIZED** — Wave 13 already incorporates upstream stability/bitrate/SWR hardening |
| **Locket Widget** | `toidicakhia/morphe-app-patches` | `f3b88ecb` (`2026-12-07`) | Locket Widget entry update & zoom descriptor note (`37221a9`) | **VERIFIED PARITY** — KazeXor Locket `1.247.3` `132/132` default patches already pass `--validate` cleanly |
| **Google Maps** | `ShindouAris/morphe-patches` | `f43cbb54` (`2026-12-07`) | `v1.9.0` Maps/general bundle update | **TRACKED & ATTRIBUTED** — credited in `docs/maps/THIRD_PARTY_NOTICES.md` |
| **Google Maps** | `v1rtu0s/morphe-googlemaps-blitzer` | `f0de6dfd` (`2026-12-05`) | `v2.9.9-blitzer.7` | **SYNCHRONIZED** — Blitzer Mobile & Wave 7 Vietmap non-root widget integrated |
| **Google Maps** | `Dan1elTheMan1el/Morphe-Patches` | `f4d7833a` (`2026-12-01`) | `v1.10.1` | **SYNCHRONIZED** — verified inside `ExtensionBridgeVerificationTest` (`app/danielthemaniel`) |
| **Google Maps** | `fangkampanat/gmaps-patches` | `0f388183` (`2026-11-02`) | MicroG-RE 7.3.0 / BYD notes | **SYNCHRONIZED** — BYD motion/EV patches verified non-root |
| **SoundCloud** | `Allvoid/arsound` | `82281b10` (`2026-12-06`) | `Arsound 1.3.6` stability fixes | **AUDITED** — SoundCloud X0R `70` patches + API 29–32 `LiquidGlassTabBar` RenderNode fix verified |
| **SoundCloud** | `2kshoka/morphe-patches` | `29c03236` (`2026-12-07`) | Release workflow update | **AUDITED** — feature superset verified in SoundCloud X0R |
| **Netflix** | `semicoloncolonel/mobile-morphe-patches` | `3b95d8fb` (`2026-12-05`) | `v1.2.3` release | **SYNCHRONIZED** — Netflix X0R `66` patches retain Widevine L1 intact + `16 KB` `libnfkill.so` |
| **Instagram** | `SysAdminDoc/HushGram` | `f222a8e0` (`2026-12-08`) | Wave 4 parity + `f222a8e0` Android 17 S25 Ultra hardware `RenderEffect` GPU blur driver probe (`BlurCheck`) | **SYNCHRONIZED (WAVE L)** — Instagram X0R **`108`** patches + shared ART-safe `AuroraGraphics.isGpuBlurOperational()` guarding all GPU blur surfaces across Aurora/Zalo/SoundCloud/Messenger |
| **Instagram** | `Sayan201/jellyfinsta-morphe` | `c63d25ad` (`2026-12-07`) | `v3.13.4` release (`c99c8b7`, `fc286f9`) | **SYNCHRONIZED** — Wave I Patch `#98` (`FLAG_IMMUTABLE` notification fix) & Wave 3 hooks already integrated |
| **Threads** | `SysAdminDoc/HushThreads` | `c031846d` (`2026-12-06`) | Still targets `457.0.0.57.74`; local probe of `458.0.0.54.164` showed 17 Redex breaks | **SYNCHRONIZED (WAVE L)** — Threads X0R `69` patches + 13-language Aurora v2.1 sync cleanly retained on `457.0.0.57.74` |
| **Messenger** | `SysAdminDoc/HushMessenger` | `9ceeac8f` (`2026-11-30`) | Source index workflow | **SYNCHRONIZED** — Messenger X0R `163` patches zero-stub superset verified |
| **Multi-App** | `Nezumi-2711/morphe-patches`, `zeldrisho/morphe-patches`, `bearinmindcat/morphe-patches` | `5fc1714d`, `7503e6fe`, `30489798` | Community CI / bundle maintenance | **AUDITED** — no new unported stable non-root patches missing from KazeXor |
| **Spotify** | `spicetify/morphe-patches`, `pablobaro/pablobaro-morphe-patches`, `johninnld/nl-morphe-patches` (GitLab) | `09c1a516` (`2026-12-08`), `7c67ff8d`, GitLab audited | Safe UX/playback/Android Auto + `09c1a516` TalkBack accessibility labels (ad/paywall strictly excluded) | **SYNCHRONIZED (WAVE L, POLICY-CLEAN)** — TalkBack `contentDescription` synced into `SpotifyTrackBookmarks`/`SpotifyWaveJEngines`; zero DRM/ad/Premium bypasses; zero `QUERY_ALL_PACKAGES` |
| **Tinder** | `WaggBR/Wagg13Patch_Morphe`, `Kirby1997/morphe-patches`, `AWTMODS/AWT-Patches` | `e5dd64e6` (`2026-12-07`), `3d21cee7`, `4c53a8c2` | Tinder `17.41`–`17.45` community patches | **EXCEEDED (WAVE L)** — migrated Tinder X0R `40` patches ahead of upstream to **`17.46.1` (`vc 17460123`)** while retaining `17.45.0` compat, zero R8 hardcoding |
| **Google Photos** | `Akash-Sriram/morphe-patches`, `bearinmindcat/morphe-patches`, `lokesh-sparrow/morphe-patches`, `RookieEnough/De-Vanced`, `rushiforai/morphe-patches` | Wave K/L (`2026-12-08`) | Google Photos `8.3.0.1035852144` declutter, backup/privacy & MicroG-RE research (Pixel/storage spoofing strictly excluded) | **INTEGRATED (WAVE L, POLICY-CLEAN)** — Photos X0R `30` non-root patches + EN/VI/TR, dual-device verified |
| **Discord** | `Kevz-ozz/Bettercord`, `fyfixCOM/Fifix`, `VenusIsJaded/Discord-Patches`, `JAPofc/JaPatch`, `Lildanlid1/discord-patches` | `643967ad` (`2026-12-08`) | Discord `356.11 - Stable` React Native / Hermes HBC98 UX, declutter & `fifix@643967ad` stability research (paid-Nitro/ToS-abuse strictly excluded) | **INTEGRATED (WAVE L, POLICY-CLEAN)** — Discord X0R `48` non-root patches, hardened ES5 `bootstrap.js` + `voice_elapsed` + ReDoS fix + `test_discord_bootstrap.mjs` |
| **Facebook** | `SysAdminDoc/Hushfacebook`, `Prophet1218/Facebook-patches`, `andrewliang25/morphe-patches`, `Just-a-lurker/facebook-patches`, `RookieEnough/De-Vanced` | `08dce2f5` & `02864a2c` (`2026-12-08`) | Facebook `589.0.0.103.55` + `08dce2f5` Breakpad-safe `Os.kill(myPid, SIGKILL)` + `02864a2c` long-press copy feature name | **SYNCHRONIZED (WAVE L, ZERO-STUB)** — Facebook X0R `24` fail-fast patches + shared `AuroraMotion.killProcessCleanly()` & `AuroraComponents.attachCopyFeatureNameOnLongPress()` across Aurora X0R v2.1 |
