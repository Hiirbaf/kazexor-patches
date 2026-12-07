# KazeXor Patches — Master Application Registry (`APP_REGISTRY.md`)

> **Repository:** https://github.com/k4z3x0r/kazexor-patches  
> **Last Updated:** `2026-12-07 (UTC+7, Wave I Multi-App Feature Superset & Parity Expansion — SoundCloud 70, Netflix 66, Instagram 98, Maps Wave 7 Vietmap Widget, Zalo 130/130 API 26 Unified atop v1.57.0 — 972 Total Patches)`  
> **Total Scale:** **`972` Non-Root Morphe Patches** (`788` Default-ON / `184` Opt-In) across **11 Android Applications** & **12 Extension Modules** (`:extensions:messenger`, `:extensions:zalo`, `:extensions:locket`, `:extensions:maps`, `:extensions:maps-car`, `:extensions:instagram`, `:extensions:soundcloud`, `:extensions:netflix`, `:extensions:threads`, `:extensions:chess`, `:extensions:spotify`, `:extensions:tinder`).

---

## 1. Authoritative Multi-App Inventory

| # | Application | Package Name | Extension Module(s) | In-App Hub & Deep Link | Total Patches (Default / Opt-In) | Non-Root Production Status | Per-App Documentation Root |
| :---: | :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| 1 | **Messenger** | `com.facebook.orca` | `:extensions:messenger` (`messenger.mpe`) | `Messenger X0R` (`zaxor-messenger://settings`) | **163** (`126` / `37`) | **VERIFIED 100% NON-ROOT** | [`docs/messenger/`](messenger/PATCH_CATALOG.md) |
| 2 | **Zalo** | `com.zing.zalo` | `:extensions:zalo` (`zalo.mpe`) | `Zalo X0R` (Settings > `Zalo X0R`) | **130** (`121` / `9`) | **VERIFIED 100% NON-ROOT** | [`docs/zalo/`](zalo/RESEARCH_AND_CATALOG.md) |
| 3 | **Locket Widget** | `com.locket.Locket` | `:extensions:locket` (`locket.mpe`) | `Locket X0R` (29 Interactive Studios) | **136** (`132` / `4`) | **VERIFIED 100% NON-ROOT** | [`docs/LOCKET_ENGINEERING_REPORT.md`](LOCKET_ENGINEERING_REPORT.md) |
| 4 | **Google Maps** | `com.google.android.apps.maps` | `:extensions:maps` + `:extensions:maps-car` | `Zaxor Maps` (Account > Customization) | **101** (`89` / `12`) | **VERIFIED 100% NON-ROOT** | [`docs/maps/`](maps/PATCH_CATALOG.md) |
| 5 | **Instagram** | `com.instagram.android` | `:extensions:instagram` (`instagram.mpe`) | `Instagram X0R` (`zaxor-instagram://settings`) | **98** (`94` / `4`) | **VERIFIED 100% NON-ROOT** | [`docs/instagram/`](instagram/PATCH_CATALOG.md) |
| 6 | **SoundCloud** | `com.soundcloud.android` | `:extensions:soundcloud` (`soundcloud.mpe`) | `SoundCloud X0R` (`zaxor-soundcloud://settings`) | **70** (`56` / `14`) | **VERIFIED 100% NON-ROOT** | [`docs/soundcloud/`](soundcloud/TEST_RESULTS.md) |
| 7 | **Netflix** | `com.netflix.mediaclient` | `:extensions:netflix` (`netflix.mpe`) | `Netflix X0R` (`zaxor-netflix://settings`) | **66** (`10` / `56`) | **VERIFIED 100% NON-ROOT** | [`docs/netflix/`](netflix/TEST_RESULTS.md) |
| 8 | **Threads** | `com.instagram.barcelona` | `:extensions:threads` (`threads.mpe`) | `Threads X0R` (`zaxor-threads://settings`) | **67** (`60` / `7`) | **VERIFIED 100% NON-ROOT** | [`docs/threads/`](threads/PATCH_CATALOG.md) |
| 9 | **Chess.com** | `com.chess` | `:extensions:chess` (`chess.mpe`) | `Chess X0R` (`zaxor-chess://settings`) | **51** (`47` / `4`) | **VERIFIED 100% NON-ROOT (Fair-Play)** | [`docs/chess/`](chess/PATCH_CATALOG.md) |
| 10 | **Spotify** | `com.spotify.music` | `:extensions:spotify` (`spotify.mpe`) | `Spotify X0R` (Floating `X0R` pill + internal shortcut · 15-tile Studio Hub) | **54** (`28` / `26`) | **VERIFIED 100% NON-ROOT (Zero DRM/Ad-Bypass)** | [`docs/spotify/`](spotify/PATCH_CATALOG.md) |
| 11 | **Tinder** | `com.tinder` (+ clone `com.tinder.x0r`) | `:extensions:tinder` (`tinder.mpe`) | `Tinder X0R` (`zaxor-tinder://settings` + Floating `X0R` pill + shortcut · 8 Studios) | **36** (`25` / `11`) | **VERIFIED 100% NON-ROOT (Zero R8 Hardcoding)** | [`docs/tinder/`](tinder/PATCH_CATALOG.md) |

---

## 2. Universal Non-Root, Legal & Policy Invariants

1. **100% Non-Root Production Runtime:** Zero `su`, Magisk, KernelSU, LSPosed, Xposed, `Runtime.exec`, `ProcessBuilder("su")`, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, or `MANAGE_EXTERNAL_STORAGE` in any default build.
2. **Zero DRM / Auth / Payment / Fair-Play Bypasses:**
   - **Netflix:** Widevine L1 & official playback licensing remain 100% intact; zero DRM decryption or paid-tier spoofing.
   - **Chess.com:** Zero Diamond paywall bypasses; Stockfish 19 / Lichess Cloud Eval / Syzygy are hard-locked fail-closed to post-game / archived / standalone analysis screens only; Lichess WebViews enforce strict HTTPS origin/port pinning (`LichessSecurity`).
   - **Spotify:** Zero DRM, entitlement/Premium spoofing, audio-capture weakening, opaque native `.so` shims, or ad-bypass hooks (enforced statically by `SpotifyExtensionSyncTest`); `SpotifySettingsActivity` is non-exported (`exported="false"`); opt-in Android Auto enforces scoped `isAllowedCarCaller` allowlist.
   - **Tinder:** Honest client-side boundary — server-validated Gold/Platinum subscriptions and server-blurred Likes You photos cannot be unlocked client-side; zero hardcoded R8 descriptors (`L[a-z][a-z0-9]{1,4};`) and zero hardcoded `0x7f...` hex IDs (CI-enforced by `TinderExtensionSyncTest`); `TinderSettingsActivity` is `exported="false"` (non-`BROWSABLE` internal deep link), own-UID-isolated `TinderSignature` (`ai.uid == Process.myUid()`), NIO symlink-safe cache cleaner, and fail-closed monotonic PBKDF2-100k/Biometric App Lock.
   - **All Apps:** Biometric/PIN App Locks enforce fail-closed `ensureUnlocked`/`confirmSensitiveChange` (including Android 9 `canAuthenticate` hardware checks & non-deadlocking cancel), `CancellationSignal` identity guards, `dispatchKeyEvent` Back trapping & leak-free Android 13+ `OnBackInvokedCallback` Proxy (`hashCode`/`equals`/`toString` + `WeakReference<Activity>` across all 11 apps), manifest `USE_BIOMETRIC` guarantees across all 11 apps, pause-time Recents blanking + per-window `FLAG_SECURE` / `OWNED_RECENTS_GUARD` ownership tracking, strict positive typed JSON backup allowlists (preserving AppLock/security keys across reset & import), AndroidKeyStore AES-256-GCM credential-vault encryption (SoundCloud), RFC 1123 + resolved-IP SSRF guards (Locket & Chess `NetEngine`) & zero-DNS IPv4/IPv6 loopback parser (Instagram), and immunity to `Master Pause` & Safe Mode; sensitive private-message, diagnostic, and JSON-backup clipboard writes attach `android.content.extra.IS_SENSITIVE = true` (API 24+); zero log-only stubs across all `972` patches.
3. **Bilingual Parity & Portability:** Every app provides instant Vietnamese / English localization, diacritic-insensitive live search, `Master Pause`, and allowlisted secret-redacted JSON settings backup/restore.
4. **License & Upstream Hygiene:** All community Morphe repositories integrated across all 11 apps are GPL-3.0 compatible and credited in root [`NOTICE`](../NOTICE) and per-app `THIRD_PARTY_NOTICES.md`.
