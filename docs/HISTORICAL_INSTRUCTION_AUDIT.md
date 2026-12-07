# Historical Instruction & Project Audit (`HISTORICAL_INSTRUCTION_AUDIT.md`)

> **Audit Date:** `2026-12-08 (UTC+7)`  
> **Repository:** [`k4z3x0r/kazexor-patches`](https://github.com/k4z3x0r/kazexor-patches)  
> **Baseline Audited:** `origin/main` @ `c0f94f0` (`v1.61.0` Wave J `994` patches + Google Maps `26.49.00`) + full Git history (`v1.0.0` → `v1.61.0`), GitHub Issues `#5`–`#12`, per-app `TASK_REGISTRY.json`, `BUG_TRACKER.md`, `RESEARCH.md`, `TEST_RESULTS.md`, and `scripts/device_coordinator.py`.

---

## 1. Historical Portfolio & Scope Disposition

Every application ever developed, registered, or present in the repository history was audited without silent omissions:

| # | Application | Package Name | Historical Origin / Latest Milestone | Current Disposition |
|---|---|---|---|---|
| 1 | **Messenger** | `com.facebook.orca` | `v1.40.0` Wave D → `v1.44.0` Wave E4 (`164→163` stub removal) → `v1.54.0` Wave G → `v1.60.0` Aurora v2 → `v1.61.0` Wave J | **ACTIVE & VERIFIED** (`165` patches, `:extensions:messenger`) |
| 2 | **Zalo** | `com.zing.zalo` | `v1.41.0` Issue #5 → `v1.53.0` Wave 11 → `v1.53.1` Issue #9 → `v1.54.0` Wave G → `v1.61.0` Wave J | **ACTIVE & VERIFIED** (`131` patches, `:extensions:zalo`; newly covered by `ZaloExtensionSyncTest`) |
| 3 | **Locket Widget** | `com.locket.Locket` | `v1.53.1` Issue #12 → `v1.55.0` Wave 13 → `v1.61.0` Wave J (30 Studios) → Android 15–18 cutout fix | **ACTIVE & VERIFIED** (`137` patches, `:extensions:locket`) |
| 4 | **Google Maps** | `com.google.android.apps.maps` | `v1.41.0` Issue #5 → `v1.49.0` Wave F → `v1.53.1` Issue #9 → `v1.58.0` Wave 7 → `v1.61.0` Wave J (`26.49.00` + `26.47.00`) → Android 10–18 FGS/Display/Insets fixes | **ACTIVE & VERIFIED** (`102` patches, `:extensions:maps` + `:extensions:maps-car`) |
| 5 | **Instagram** | `com.instagram.android` | `v1.39.0` Wave 1 (`80`) → `v1.43.0` Wave 2 (`95`) → `v1.50.0` Wave 3 (`97`) → `v1.58.0` Wave I (`98`) → `v1.61.0` Wave J | **ACTIVE & VERIFIED** (`100` patches, `:extensions:instagram`) |
| 6 | **SoundCloud** | `com.soundcloud.android` | `v1.49.0` Wave F → `v1.53.0` Wave C (`67`) → `v1.58.0` Wave I (`70`) → `v1.61.0` Wave J → API 29–32 `LiquidGlassTabBar` RenderNode skip fix | **ACTIVE & VERIFIED** (`72` patches, `:extensions:soundcloud`) |
| 7 | **Netflix** | `com.netflix.mediaclient` | `v1.49.0` Wave F → `v1.57.0` Wave B (`65`) → `v1.58.0` Wave I (`66`) → `v1.61.0` Wave J → API 26/36–38 `NetflixRotationLock` fix | **ACTIVE & VERIFIED** (`68` patches, `:extensions:netflix`) |
| 8 | **Threads** | `com.instagram.barcelona` | `v1.46.0` Wave 3 (`58`) → `v1.48.0` Wave 4 (`67`) → `v1.61.0` Wave J | **ACTIVE & VERIFIED** (`69` patches, `:extensions:threads`; newly covered by `ThreadsExtensionSyncTest`) |
| 9 | **Chess.com** | `com.chess` | `v1.49.0` Wave F → `v1.52.0` Wave 3 (`51`) → `v1.61.0` Wave J → 4.10.29+ `AppTypes` + API 28–29 AppLock + `BridgeBenchmark` SSRF fix | **ACTIVE & VERIFIED** (`52` patches, `:extensions:chess`) |
| 10 | **Spotify** | `com.spotify.music` | `v1.41.0` Wave E (`41`) → `v1.45.0` Wave 2 (`44`) → `v1.52.0` Wave 3+4+F (`54`, `SP-010`) → `v1.61.0` Wave J | **ACTIVE & VERIFIED** (`58` patches, `:extensions:spotify`) |
| 11 | **Tinder** | `com.tinder` | `v1.56.0` Wave 1 (`36`) → `v1.61.0` Wave J (zero hardcoded R8 descriptors / `0x7f...` IDs, honest client-side boundary) | **ACTIVE & VERIFIED** (`40` patches, `:extensions:tinder`) |
| — | *ChatGPT* | `com.openai.chatgpt` | Explicitly removed by repository owner in commit `42ab9f0` (`chore(chatgpt): remove ChatGPT patches, extension, and docs`, `2026-12-06`). Only stale Gradle cache directory remained locally outside Git tracking. | **EXPLICITLY REMOVED BY OWNER** — documented honestly; NOT silently omitted and NOT restored against owner intent. |

---

## 2. Recovered Historical Requirements & Bug/Issue Resolutions

| Historical Source | Requirement / Issue | Disposition & Regression Guard |
|---|---|---|
| **GitHub Issue #5** | Google Maps & Zalo MicroG-RE hidden-account visibility guidance | **VERIFIED PRESERVED** (`MicroG.java`, `ZaloMicroGSupport.java`) |
| **GitHub Issue #6** | Remove abandoned Zalo native `PeerJNI.zrtc_peer_start_record_audio` call recording hook | **VERIFIED PRESERVED + LOCKED BY TEST** (`ZaloExtensionSyncTest` fails build if non-comment code ever references `zrtc_peer_start_record_audio`) |
| **GitHub Issues #7 & #8** | Chess.com Fair-Play post-game-only Stockfish + Lichess security isolation & backup allowlist | **VERIFIED PRESERVED** (`Analysis.java`, `LichessSecurity`, `ChessCompatAndUpstreamTest`) |
| **GitHub Issue #9** | Exact MicroG-RE 7.5.0 account privacy navigation path in Maps & Zalo | **VERIFIED PRESERVED** (`MicroG.java`, `ZaloMicroGSupport.java`) |
| **GitHub Issue #12** | Locket Captions instant picker tap + Live YouTube Music / MediaSession Now Playing sync | **VERIFIED PRESERVED** (`LocketMediaListenerService`, `LocketLiveMusicReader`, `LocketNowPlayingSync` hardened for API 33+) |
| **Wave E4 / Section 27** | Zero log-only / fake-toggle patches (removed Messenger `ShowRemoveContactPatch` `164→163`) | **VERIFIED PRESERVED** (`0` fake switches / `0` empty patch blocks across all 972 patches) |
| **Wave F & G Security Mandate** | 100% Non-Root runtime, `USE_BIOMETRIC` manifest parity, Predictive Back Proxy (`hashCode`/`equals`/`toString` + `WeakReference`), `OWNED_RECENTS_GUARD`, `IS_SENSITIVE` clipboard, strict JSON backup allowlists, SSRF guards | **VERIFIED PRESERVED & EXPANDED** (`BridgeBenchmark.java` SSRF/port/token-newline gap closed; `portfolio_quality_gate.py` enforces non-root & secret checks across all 1,926 production files) |
| **Aurora X0R v1 & v2 (`b556468`)** | Shared zero-dependency futuristic UI across all 11 apps (`0.25×` AGSL shader, 6s settle, 14 WCAG AA themes, `AuroraRingGauge`) | **UPGRADED FOR ANDROID 7–18** (`AuroraMotion` API 24–38 cutout/nav-bar/WindowMetrics, `AuroraConfig` adaptive legacy/low-RAM default + release labels, `AuroraAboutDialog` release label telemetry) |
| **Spotify `SP-010`** | Remove `QUERY_ALL_PACKAGES` from `AndroidAutoSupportPatch` (use scoped `<queries>`) | **CODE VERIFIED + DOC FIXED** (`docs/spotify/RESEARCH.md:20` stale mention corrected) |
| **Host-Wide FIFO Device Locking** | Mandatory exclusive lock before any ADB write/install/launch on `49d8c506` & `127.0.0.1:16544`; never clobber user personal stock apps | **VERIFIED ENFORCED** (`scripts/device_coordinator.py` + `docs/DEVICE_COORDINATION.md`) |

---

## 3. Historical Contradictions Resolved Under Current GOAL

1. **Legacy `minSdk = 26` vs. Android 7.0–7.1 (API 24–25) Shared-UI Support:** Stock Spotify `9.2.6.2785` declares `minSdk = 24`, while Morphe's `patches/build.gradle.kts` sets D8 `minApiLevel = 26` and AnimalSniffer `gummy-bears-api-26`. Resolution: kept `shared-ui` (`Aurora X0R`) 100% API 24–38 clean (zero API 26+ unguarded constants, outlined `Api28Cutout`, automatic `PERF_PERFORMANCE` default on API 24–25 / low-RAM devices) while honestly documenting each app's actual stock `minSdk` (`24`–`32`) and D8 baseline in [`ANDROID_COMPATIBILITY_MATRIX.md`](ANDROID_COMPATIBILITY_MATRIX.md).
2. **Legacy `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` vs. Android 15–18 (`targetSdk >= 35`):** Older dialog code in `AuroraMotion` and Locket used `SHORT_EDGES`, which Android 15–18 rejects with `IllegalArgumentException` on non-floating edge-to-edge windows. Resolution: upgraded all 4 call sites to `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (`3`) on API 30–38 and locked the invariant permanently into `scripts/portfolio_quality_gate.py` (`A15_CUTOUT_SHORT_EDGES`).
3. **Stale Documentation Counts (`10 apps`, `60`/`62`/`97`/`164` patches):** Superseded by verified live counts (`11 apps`, `12 extension modules`, `994` patches on unified `v1.61.0` Wave J + Android 7–18 baseline).
