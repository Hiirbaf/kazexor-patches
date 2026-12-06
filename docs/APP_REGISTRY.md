# KazeXor Patches — Master Multi-App Engineering Registry

> **Repository:** [`k4z3x0r/kazexor-patches`](https://github.com/K4Z3X0R/kazexor-patches) · **License:** GPL-3.0 · **Bundle Format:** Morphe `.mpp` (`v1.28.0`) · **Non-Root Guarantee:** 100% of production features across all 7 apps run on ordinary non-rooted Android devices.

## Portfolio Overview (7 Applications · 636 Patches)

| # | Application | Package Name | In-App Control Hub | Patch Count | Target Verified Versions | Extension Module | Documentation Suite | Status |
|---:|---|---|---|---:|---|---|---|---|
| 1 | **Spotify** | `com.spotify.music` | `Spotify X0R` (`zaxor-spotify://settings`) | **41** (1 base + 40 features) | `9.2.6.2785` (`149179431`), `9.2.4.2659` (`148916405`), `9.2.4.2644` | `extensions/spotify` | [`docs/spotify/`](spotify/PATCH_CATALOG.md) | **SHIPPED / VERIFIED** (Multi-version + Non-Root Android 12 + Physical ARM64 Android 15 + Visual & Adversarial Audit PASS) |
| 2 | **Messenger** | `com.facebook.orca` | `Messenger X0R` (`zaxor-messenger://settings`) | **161** | `589.0.0.118.98`, `588.1.0.66.98` | `extensions/messenger` | [`docs/messenger/`](messenger/PATCH_CATALOG.md) | **SHIPPED / VERIFIED** |
| 3 | **Zalo** | `com.zing.zalo` | `Zalo X0R` | **116** | `26.12.01` (`261201901`) | `extensions/zalo` | [`docs/zalo/`](zalo/RESEARCH_AND_CATALOG.md) | **SHIPPED / VERIFIED** |
| 4 | **Locket Widget** | `com.locket.Locket` | `Locket X0R` | **113** | `1.247.3` (`636`), `1.247.1` | `extensions/locket` | [`docs/LOCKET_ENGINEERING_REPORT.md`](LOCKET_ENGINEERING_REPORT.md) | **SHIPPED / VERIFIED** |
| 5 | **Google Maps** | `com.google.android.apps.maps` | `Zaxor Maps` | **92** | `26.47.00.1022347503`, `26.44.06.1006895251` | `extensions/maps`, `extensions/maps-car` | [`docs/maps/`](maps/PATCH_CATALOG.md) | **SHIPPED / VERIFIED** |
| 6 | **SoundCloud** | `com.soundcloud.android` | `SoundCloud X0R` (`zaxor-soundcloud://settings`) | **57** | `2026.12.03-release` – `2026.08.26-release` | `extensions/soundcloud` | [`docs/soundcloud/`](soundcloud/TEST_MATRIX.md) | **SHIPPED / VERIFIED** |
| 7 | **Netflix** | `com.netflix.mediaclient` | `Netflix X0R` (`zaxor-netflix://settings`) | **56** | `9.95.0` (`74918`), `9.88.0–9.96.0` | `extensions/netflix` | See [`README.md`](../README.md#netflix-56-bản-vá) | **SHIPPED / VERIFIED** |

## Shared Governance & Quality Bar Across All 7 Apps

1. **Bilingual In-App Settings Hub (`Tiếng Việt` / `English`)**: Every app ships with live toggles, diacritic-insensitive search, global **Master Pause**, **CrashGuard Safe Mode**, and allowlisted JSON backup/restore (redacting sensitive secrets/PINs).
2. **Android API 26 Minimum Enforcement**: `:patches:checkAndroidApi` (`AnimalSniffer`) validates all 636 patches and bundled dependencies after D8 desugaring.
3. **Zero Regressions Across Portfolio**: Full `:patches:test` and all 7 `:extensions:*:test` unit suites run together before release.
4. **Dual Host-Wide Shared-Device FIFO Coordination**: All physical & emulator device testing uses both `scripts/device_coordinator.py` and `tools/device-coordinator/zaxor_device_coordinator.py` with heartbeat renewal, timestamp-scoped logcat (never `logcat -c`), and guaranteed lock release.
