# KazeXor Patches — Master Application Registry (`APP_REGISTRY.md`)

> **Repository:** https://github.com/k4z3x0r/kazexor-patches  
> **Last Updated:** `2026-12-08 (UTC+7, Wave J v1.61.0 — Universal 11-App Feature Superset & Google Maps 26.49.00 Migration — 994 Total Patches)`  
> **Total Scale:** **`994` Non-Root Morphe Patches** (`804` Default-ON / `190` Opt-In) across **11 Android Applications** & **12 Extension Modules** (`:extensions:messenger`, `:extensions:zalo`, `:extensions:locket`, `:extensions:maps`, `:extensions:maps-car`, `:extensions:instagram`, `:extensions:soundcloud`, `:extensions:netflix`, `:extensions:threads`, `:extensions:chess`, `:extensions:spotify`, `:extensions:tinder`).

---

## 1. Authoritative Multi-App Inventory

| # | Application | Package Name | Extension Module(s) | In-App Hub & Deep Link | Total Patches (Default / Opt-In) | Non-Root Production Status | Per-App Documentation Root |
| :---: | :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| 1 | **Messenger** | `com.facebook.orca` | `:extensions:messenger` (`messenger.mpe`) | `Messenger X0R` (`zaxor-messenger://settings`) | **165** (`127` / `38`) | **VERIFIED 100% NON-ROOT** | [`docs/messenger/`](messenger/PATCH_CATALOG.md) |
| 2 | **Locket Widget** | `com.locket.Locket` | `:extensions:locket` (`locket.mpe`) | `Locket X0R` (30 Interactive Studios) | **137** (`133` / `4`) | **VERIFIED 100% NON-ROOT** | [`docs/LOCKET_ENGINEERING_REPORT.md`](LOCKET_ENGINEERING_REPORT.md) |
| 3 | **Zalo** | `com.zing.zalo` | `:extensions:zalo` (`zalo.mpe`) | `Zalo X0R` (Settings > `Zalo X0R`) | **131** (`122` / `9`) | **VERIFIED 100% NON-ROOT** | [`docs/zalo/`](zalo/RESEARCH_AND_CATALOG.md) |
| 4 | **Google Maps** | `com.google.android.apps.maps` | `:extensions:maps` + `:extensions:maps-car` | `Zaxor Maps` (Account > Customization) | **102** (`89` / `13`) | **VERIFIED 100% NON-ROOT (`26.49.00` + `26.47.00`)** | [`docs/maps/`](maps/PATCH_CATALOG.md) |
| 5 | **Instagram** | `com.instagram.android` | `:extensions:instagram` (`instagram.mpe`) | `Instagram X0R` (`zaxor-instagram://settings`) | **100** (`96` / `4`) | **VERIFIED 100% NON-ROOT** | [`docs/instagram/`](instagram/PATCH_CATALOG.md) |
| 6 | **SoundCloud** | `com.soundcloud.android` | `:extensions:soundcloud` (`soundcloud.mpe`) | `SoundCloud X0R` (`zaxor-soundcloud://settings`) | **72** (`58` / `14`) | **VERIFIED 100% NON-ROOT** | [`docs/soundcloud/`](soundcloud/TEST_RESULTS.md) |
| 7 | **Threads** | `com.instagram.barcelona` | `:extensions:threads` (`threads.mpe`) | `Threads X0R` (`zaxor-threads://settings`) | **69** (`62` / `7`) | **VERIFIED 100% NON-ROOT** | [`docs/threads/`](threads/PATCH_CATALOG.md) |
| 8 | **Netflix** | `com.netflix.mediaclient` | `:extensions:netflix` (`netflix.mpe`) | `Netflix X0R` (`zaxor-netflix://settings`) | **68** (`10` / `58`) | **VERIFIED 100% NON-ROOT (Widevine L1 Intact)** | [`docs/netflix/`](netflix/TEST_RESULTS.md) |
| 9 | **Spotify** | `com.spotify.music` | `:extensions:spotify` (`spotify.mpe`) | `Spotify X0R` (Floating `X0R` pill + internal shortcut · Studio Hub) | **58** (`32` / `26`) | **VERIFIED 100% NON-ROOT (Zero DRM/Ad-Bypass)** | [`docs/spotify/`](spotify/PATCH_CATALOG.md) |
| 10 | **Chess.com** | `com.chess` | `:extensions:chess` (`chess.mpe`) | `Chess X0R` (`zaxor-chess://settings`) | **52** (`48` / `4`) | **VERIFIED 100% NON-ROOT (Fair-Play)** | [`docs/chess/`](chess/PATCH_CATALOG.md) |
| 11 | **Tinder** | `com.tinder` (+ clone `com.tinder.x0r`) | `:extensions:tinder` (`tinder.mpe`) | `Tinder X0R` (`zaxor-tinder://settings` + Floating `X0R` pill + shortcut) | **40** (`27` / `13`) | **VERIFIED 100% NON-ROOT (Zero R8 Hardcoding)** | [`docs/tinder/`](tinder/PATCH_CATALOG.md) |

---

## 2. Universal Non-Root, Legal & Policy Invariants

1. **100% Non-Root Production Runtime:** Zero `su`, Magisk, KernelSU, LSPosed, Xposed, `Runtime.exec`, `ProcessBuilder("su")`, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, or `MANAGE_EXTERNAL_STORAGE` in any default build.
2. **Zero DRM / Auth / Payment / Fair-Play Bypasses:**
   - **Netflix:** Widevine L1 & official playback licensing remain 100% intact; zero DRM decryption or paid-tier spoofing.
   - **Chess.com:** Zero Diamond paywall bypasses; Stockfish 19 / Lichess Cloud Eval / Syzygy are hard-locked fail-closed to post-game / archived / standalone analysis screens only; Lichess WebViews enforce strict HTTPS origin/port pinning (`LichessSecurity`).
   - **Spotify:** Zero DRM, entitlement/Premium spoofing, audio-capture weakening, opaque native `.so` shims, or ad-bypass hooks (enforced statically by `SpotifyExtensionSyncTest`); `SpotifySettingsActivity` is non-exported (`exported="false"`); opt-in Android Auto enforces scoped `isAllowedCarCaller` allowlist.
   - **Tinder:** Honest client-side boundary — server-validated Gold/Platinum subscriptions and server-blurred Likes You photos cannot be unlocked client-side; zero hardcoded R8 descriptors (`L[a-z][a-z0-9]{1,4};`) and zero hardcoded `0x7f...` hex IDs (CI-enforced by `TinderExtensionSyncTest`); `TinderSettingsActivity` is `exported="false"` (non-`BROWSABLE` internal deep link), own-UID-isolated `TinderSignature` (`ai.uid == Process.myUid()`), NIO symlink-safe cache cleaner, and fail-closed monotonic PBKDF2-100k/Biometric App Lock.
   - **All Apps:** Biometric/PIN App Locks enforce fail-closed `ensureUnlocked`/`confirmSensitiveChange` (including Android 9 `canAuthenticate` hardware checks & non-deadlocking cancel), `CancellationSignal` identity guards, `dispatchKeyEvent` Back trapping & leak-free Android 13+ `OnBackInvokedCallback` Proxy (`hashCode`/`equals`/`toString` + `WeakReference<Activity>` across all 11 apps), manifest `USE_BIOMETRIC` guarantees across all 11 apps, pause-time Recents blanking + per-window `FLAG_SECURE` / `OWNED_RECENTS_GUARD` ownership tracking, strict positive typed JSON backup allowlists (preserving AppLock/security keys across reset & import), AndroidKeyStore AES-256-GCM credential-vault encryption (SoundCloud), RFC 1123 + resolved-IP SSRF guards (Locket & Chess `NetEngine`) & zero-DNS IPv4/IPv6 loopback parser (Instagram), and immunity to `Master Pause` & Safe Mode; sensitive private-message, diagnostic, and JSON-backup clipboard writes attach `android.content.extra.IS_SENSITIVE = true` (API 24+); zero log-only stubs across all `994` patches.
3. **Bilingual Parity & Portability:** Every app provides instant Vietnamese / English localization, diacritic-insensitive live search, `Master Pause`, and allowlisted secret-redacted JSON settings backup/restore.
4. **License & Upstream Hygiene:** All community Morphe repositories integrated across all 11 apps are GPL-3.0 compatible and credited in root [`NOTICE`](../NOTICE) and per-app `THIRD_PARTY_NOTICES.md`.
