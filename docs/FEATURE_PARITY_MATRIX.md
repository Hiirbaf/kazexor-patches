# Cross-Application Feature & Security Parity Matrix (`FEATURE_PARITY_MATRIX.md`)

> **Scope:** All **14 Active Applications** (**15 Extension Modules**, **`1,104` Non-Root Patches**) in `k4z3x0r/kazexor-patches` (Wave K unified atop `v1.62.0`).  
> **Last Updated:** `2026-12-08 (UTC+7)`

| Application | Patches (Def/Opt) | Aurora X0R v2 (14 Themes + Studio + About) | Bilingual VI/EN + Search | Biometric / PIN App Lock (`USE_BIOMETRIC`) | Recents `FLAG_SECURE` Shield | API 33+ Predictive Back Proxy | Master Pause | Allowlisted JSON Backup | `IS_SENSITIVE` Clipboard | Clone / Side-by-Side | Android 7–18 Hardened | Dedicated Extension Sync Test |
|---|---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| **Messenger** | **165** (`127`/`38`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`minSdk 28`, `target 37`) | `MessengerExtensionSyncTest` |
| **Zalo** | **131** (`122`/`9`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`minSdk 26`, `target 37`) | **`ZaloExtensionSyncTest` (NEW)** |
| **Locket Widget** | **137** (`133`/`4`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`.zaxor` AES-GCM) | Yes | N/A | **Yes (API 35–38 cutout + API 33 receiver fixed)** | `LocketWave13FeaturesTest` + JUnit |
| **Google Maps** | **102** (`89`/`13`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (MicroG-RE) | **Yes (`26.49`+`26.47`, API 29 `getDisplay`/insets + API 31–38 FGS + orient fixed)** | **`MapsExtensionSyncTest` (UPGRADED + `maps-car`)** |
| **Instagram** | **108** (`104`/`4`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`com.instagram.x0r`) | Yes (`minSdk 28`, `target 37`, Wave 4 + Wave J + Patch `#98`) | `InstagramExtensionSyncTest` |
| **SoundCloud** | **72** (`58`/`14`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes (AES-GCM vault) | Yes | Opt-in | **Yes (API 29–32 `LiquidGlassTabBar` RenderNode skip fixed)** | `SoundCloudExtensionSyncTest` |
| **Netflix** | **68** (`10`/`58`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | N/A | **Yes (API 26/36–38 `NetflixRotationLock` + 16 KB `libnfkill.so`)** | `NetflixExtensionSyncTest` |
| **Threads** | **69** (`62`/`7`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`.zaxor`) | Yes (`minSdk 28`, `target 37`, 88/88 ELF 16 KB) | **`ThreadsExtensionSyncTest` (NEW)** |
| **Chess.com** | **52** (`48`/`4`) | Yes (Royal Atelier bridge) | Yes | **Yes (API 28–29 PIN lockout fixed, fail-closed)** | Yes | Yes | Yes | Yes | Yes | Yes (`com.chess.x0r`) | **Yes (4.10.29+ `AppTypes` + API 37 `ACCESS_LOCAL_NETWORK` + SSRF)** | `ChessExtensionSyncTest` + **`ChessCompatAndUpstreamTest` (NEW)** |
| **Spotify** | **58** (`32`/`26`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`com.spotify.music.x0r`) | **Yes (`minSdk 24`, `target 37`, 0 `QUERY_ALL_PACKAGES`)** | `SpotifyExtensionSyncTest` |
| **Tinder** | **40** (`27`/`13`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`com.tinder.x0r`) | Yes (`minSdk 32`, `target 36`, 0 hardcoded R8) | `TinderExtensionSyncTest` |
| **Discord** | **48** (`33`/`15`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`com.discord.x0r`) | Yes (`minSdk 26`, `target 36`, 45/45 ELF 16 KB, HBC98) | **`DiscordExtensionSyncTest` (NEW)** |
| **Google Photos** | **30** (`20`/`10`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`.photos.x0r`) | Yes (`minSdk 26`, `target 37`, 44/44 ELF 16 KB, MicroG-RE) | **`PhotosExtensionSyncTest` (NEW)** |
| **Facebook** | **24** (`17`/`7`) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes (`.katana.x0r`) | Yes (`minSdk 26`, `target 37`, 15/15 ELF 16 KB, 0 Redex `LX/*`) | **`FacebookExtensionSyncTest` (NEW)** |

### Portfolio-Wide Automated Gates
- **`ExtensionBridgeVerificationTest` (UPGRADED — 15 MODULES):** Scans all **15 compiled `.mpe` DEX archives** (`messenger`, `zalo`, `locket`, `maps`, `maps-car`, `instagram`, `soundcloud`, `netflix`, `threads`, `chess`, `spotify`, `tinder`, `photos`, `discord`, `facebook`) and verifies every Kotlin patch bytecode invocation & field reference across `app/zaxor/extension`, `app/zaxor/aurora`, `org/ungoogled`, `patches/maps/gearslip`, `app/danielthemaniel`, `nl/johninnl`, and `app/waze/elevenlabs` (`0` broken bridges).
- **`scripts/portfolio_quality_gate.py` (PASSED STRICT):** Automated static gate across all `2,010` production source/resource files (`2,277` secret-scanned files) enforcing zero root/exec tokens, zero forbidden permissions, zero hardcoded secrets, 16 KB ELF alignment on all bundled `.so` binaries, zero Android 15–18 unguarded `SHORT_EDGES` cutout calls, zero Android 12–18 `START_STICKY` location FGS services, zero Android 17 `System.load()` hazards, and zero API 26+ unguarded constants in `shared-ui` (`0` blockers, `0` warnings).
