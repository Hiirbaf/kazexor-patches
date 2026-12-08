# Pre-Release Engineering & Verification Checklist (`RELEASE_CHECKLIST.md`)

> **Verification Cycle:** **Wave M** — Exhaustive Multi-App Feature Gap Audit & Superset Expansion (`+80` verified zero-stub patches: `1,104 → 1,184` across all 14 apps, `1,506` external candidates 100% accounted across `107` active providers; atop `v1.64.0`)  
> **Verification Date:** `2026-12-08 (UTC+7)`  
> **Overall Release Readiness:** **GO / VERIFIED**

---

## 1. Automated Static, Build, Unit-Test & API Gates

| Gate | Command / Tool | Observed Result | Status |
|---|---|---|---|
| **Executable Feature Gap & Candidate Accountability Gate** | `python scripts/feature_gap_gate.py --root . --strict` | `apps=14`, `live_patches=1184`, `candidates=1506` (`913` Already Impl, `88` Wave M Verified, `33` Dup, `82` Policy-Excluded, `7` License-Restricted, `383` Incompatible, `0` unresolved), positive GPL-3.0 SPDX allowlist & exact `owner/repo` `NOTICE` check, `blockers=0`, `warnings=0` | **PASS** |
| **Automated Quality, Non-Root, Secret & `I18N_BARE_CASE_FOLD` Gate** | `python scripts/portfolio_quality_gate.py --root . --strict-warnings` | `prod_files=2029`, `secret_files=2299`, `so_16kb=1/1`, `blockers=0`, `warnings=0` | **PASS** |
| **Discord ES5 / Strict-Mode / ReDoS Unit Tests** | `node scripts/test_discord_bootstrap.mjs` | All assertions green (all `+26` Wave M superset transforms/guards, 40k-space `<100ms` $O(n)$ ReDoS guard, frozen `editMessage`/`sendMessage`/`FluxDispatcher`/`patchExportObject`, `LOGOUT` purge, `auto_mute_new_servers` reconnect guard, `leave_empty_voice` occupancy, `open_spotify_in_app` HTTPS fallback) | **PASS** |
| **Device Coordinator Unit Tests** | `python scripts/test_device_coordinator.py` | `8 / 8` OK (`0.026s`) | **PASS** |
| **Full Multi-Module Gradle Tests, Assemble & AnimalSniffer API 26** | `.\gradlew.bat --no-daemon test :patches:assemble :patches:checkAndroidApi :patches:generatePatchesList` | **BUILD SUCCESSFUL (`53s`, `768` actionable tasks)** — all **15 extension modules** + `shared-ui` (`AuroraDesignSystemTest`) + `:patches:test` (`ExtensionBridgeVerificationTest` 15 `.mpe`, `1,184` patches) PASS, **`0` AnimalSniffer API 26 violations** | **PASS** |

---

## 2. Independent Specialist Reviews (Wave M)

| Specialist | Scope Audited | Findings Remediated | Verdict |
|---|---|---|---|
| **Independent `code-reviewer`** | Full Wave M diff across Facebook (`+29`), Instagram (`+20`), Discord (`+26` incl. `bootstrap.js`), Messenger (`+2`), SoundCloud (`+2`), Spotify (`+1`), `scripts/feature_gap_gate.py`, `NOTICE` | Round 1: `4` Critical, `8` High, `8` Medium, `7` Low — **27 / 27 resolved** (Spotify `onStartup` post-`onApplicationCreate` anchor, Messenger build-time `REMOVE_QUICKSNAP` + `default-state=false`, Facebook `markFeedUnitSeen` at `callIdx` + `fbFindFreeLocalAt` convergence + `PUBLIC` visibility widening + `invoke-direct` + `INVOKE_VIRTUAL_RANGE` + `isOwnPackage`, Instagram `keepHomeTopBarPatch` 2-local `from16` + CFG-ordered `InstagramFlagLoadEngine` + `igParamVReg(5)` + `cdsAppIdField` `PUBLIC`, SoundCloud 1-for-1 `setVisible` bridge + cached reflection, Discord `VoiceStateStore` / `knownGuilds` / HTTPS Spotify fallback / cross-module pin & clipboard) | **Round 2: `APPROVED`** (`0C / 0H / 0M`, fresh `--rerun-tasks` PASS) |
| **Independent `security-auditor`** | Full Wave M diff + non-root purity, secret/PII leakage, `bootstrap.js` ReDoS & strict-mode frozen objects, policy boundaries, GPL-3.0 supply-chain | Round 1: `2` High, `2` Medium, `2` Low — **6 / 6 resolved** ($O(n)$ `stripTrailingHorizontalWs` `7,152.4ms → 0.20ms`, strict-mode frozen-safe `editMessage`/`sendMessage`/`FluxDispatcher`/`patchExportObject`, `auto_mute_new_servers` `knownGuilds` + `joined_at` + rate-limit, `feature_gap_gate.py` positive SPDX allowlist & exact `owner/repo` `NOTICE` + accurate Wave M Facebook credits, `LOGOUT` heap purge + `voice_elapsed` bridge minimization, `FacebookSupersetHooks` `isOwnPackage` + `Files.isSymbolicLink`) | **Round 2: `APPROVED`** (`0C / 0H / 0M / 0L`, `GATE_FAIL_CLOSED_PASS`, `ROUND2_PROBE_PASS`) |

---

## 3. Verified Signed Patched APKs (14 / 14 Targets Across All 14 Apps — Wave M)

Built with `morphe-desktop-2.6.3-all.jar patch --validate` (signed with `morphe.keystore`), verified with Android SDK Build Tools `36.0.0` (`apksigner verify`, `dexdump -c` on all **`221 / 221`** DEX files, `aapt2 dump permissions` diffed against stock showing **`0` forbidden permissions added**):

| # | Target | Package Name | Size (MB) | `dexdump -c` | `apksigner` | Added Forbidden Perms | Patched APK SHA-256 |
|---|---|---|---:|---:|---:|---:|---|
| 1 | **Facebook `589.0.0.103.55` Clone (+All 29 Wave M)** | `com.facebook.katana.x0r` | `139.86` | `36/36 PASS` | `RC=0` | `0` | `257147937CEBCCE623793421C275CF932883BB4C68EAC99E442373C7B4ED5E78` |
| 2 | **Instagram `457.0.0.55.73` Clone (+All 20 Wave M)** | `com.instagram.x0r` | `169.27` | `36/36 PASS` | `RC=0` | `0` | `5098D2D7E85DB9EA734895A9D2457114B25D154FCD713B7D8224FE8644064442` |
| 3 | **Discord `356.11` Clone (+All 26 Wave M)** | `com.discord.x0r` | `248.05` | `5/5 PASS` | `RC=0` | `0` | `93A27956FCBE4767018F1CA9304A8B3CBBF135E002A2044BBDF944FC0F906D7D` |
| 4 | **Messenger `589.0.0.118.98` Clone (+Wave M)** | `com.facebook.orca.x0r` | `114.43` | `21/21 PASS` | `RC=0` | `0` | `FAE3BD163FCF87468AB7D0480A1CC1964C38F8A0715A4ED52BF42FBB3849036F` |
| 5 | **SoundCloud `2026.12.03` (+Wave M)** | `com.soundcloud.android` | `54.04` | `12/12 PASS` | `RC=0` | `0` | `3982E5DAD12D63ADE8AB9E23BD6894ADC542DB61D942D6E4218FDC1EB52B3BBC` |
| 6 | **Spotify `9.2.6.2785` Clone (+Wave M)** | `com.spotify.music.x0r` | `155.70` | `16/16 PASS` | `RC=0` | `0` | `4C43D37E1BF9198C6468A6A075368B3F070E859986585F17516123D1DA40263D` |
| 7 | **Locket Widget `1.247.3`** | `com.locket.Locket` | `193.17` | `7/7 PASS` | `RC=0` | `0` | `3949D654D715EA66E7A30BF6AAF130C7E8C5832A9A3AE01F2994FF6CF48C24C4` |
| 8 | **Zalo `26.12.01` Clone** | `com.zing.zalo.clone` | `178.60` | `8/8 PASS` | `RC=0` | `0` | `6F63199E5D19C44142EBF883D7EE508E0F903CD12309EAAB2914DD22E9211B31` |
| 9 | **Google Maps `26.49.00` Clone** | `app.zaxor.android.apps.maps` | `267.09` | `14/14 PASS` | `RC=0` | `0` | `A14239A2D753314149D98F01A1F499AFFA71E36F19089969E12722B601E3437D` |
| 10 | **Threads `457` ARM64 Clone** | `com.instagram.barcelona.zaxor` | `161.88` | `24/24 PASS` | `RC=0` | `0` | `811391A1D0908B2CFBEA85D8BD1166D37F7FE98A3BD7529D7D6EE4AB30527FC3` |
| 11 | **Netflix `9.95.0`** | `com.netflix.mediaclient` | `62.06` | `8/8 PASS` | `RC=0` | `0` | `4FE8F9151FE8CB979562D7FE65A83B193AD148A50A01C09332E7E717145AD55D` |
| 12 | **Chess.com `4.10.33`** | `com.chess` | `223.34` | `10/10 PASS` | `RC=0` | `0` | `AF2F46507F2E6D74D4AAD706660AC7ACDEFFD5F44CC722D31EA65D88A836B9A9` |
| 13 | **Tinder `17.46.1` Clone** | `com.tinder.x0r` | `92.75` | `13/13 PASS` | `RC=0` | `0` | `800F085FD3586C0E44C3710C7B6CE360C83414E4C327AC1D67E0816227D5DA9A` |
| 14 | **Google Photos `8.3.0` Clone** | `com.google.android.apps.photos.x0r` | `216.15` | `11/11 PASS` | `RC=0` | `0` | `722516A9A7F8D9F1B8FE353738BBE4F40B5273A9CDADDE5A36C932F5E2040C20` |

---

## 4. FIFO-Coordinated Real-Device E2E Verification (Wave M)

Exclusive device lock acquired, heartbeated, and cleanly released via `scripts/device_coordinator.py` (`job_id=zaxor-patches-wave-m-aa94c4adea`, `released=True`, `next_queued_job_id=None`):

### Physical ARM64 Android 15 (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, 120Hz)
- **14 / 14 Apps PASS (100% — `ART verify=Success`, all 14 live PIDs alive, `0` FATAL EXCEPTION / `0` VerifyError / `0` IllegalAccessError / `0` ActivityNotFoundException, all 10 personal stock Play Store apps 100% untouched):**
  - `Facebook Clone` (`pid=26435`, `235.0 MB`, `p50=89ms`) · `Instagram Clone` (`pid=26550`, `159.1 MB`, `p50=69ms`) · `Discord Clone` (`pid=26551`, `246.8 MB`, `p50=133ms`) · `Messenger Clone` (`pid=27441`, `367.8 MB`, `p50=200ms`) · `SoundCloud` (`pid=28095`, `166.7 MB`, `p50=250ms`, `ZaxorSoundCloud` runtime attached) · `Spotify Clone` (`pid=28553`, `170.2 MB`, `p50=150ms`) · `Locket` (`pid=28960`, `226.0 MB`, `p50=30ms`) · `Zalo Clone` (`pid=29339`, `219.4 MB`) · `Maps 26.49 Clone` (`pid=29836`, `149.9 MB`) · `Threads ARM64 Clone` (`pid=30191`, `150.4 MB`) · `Netflix` (`pid=30619`, `105.2 MB`) · `Chess` (`pid=30934`, `193.8 MB`) · `Tinder 17.46.1 Clone` (`pid=31280`, `114.6 MB`) · `Photos Clone` (`pid=32099`, `128.1 MB`, `p50=85ms`).
- *(Note: Non-Root Android 12L emulator `127.0.0.1:16544` was offline during Wave M run; Wave L verified 14/15 live PIDs + Turkish UI on `127.0.0.1:16544` and all Wave M changes passed `portfolio_quality_gate.py` strict non-root + AnimalSniffer API 26 + 14/14 physical Android 15 E2E.)*

---

## 5. Git, Release & Remote CI Checklist
- [x] Branch `feat/wave-m-feature-superset` clean atop `v1.64.0`; `gradle.properties` untouched so `release.yml` semantic-release auto-cuts `v1.65.0`.
- [x] Temporary scratch/APK artifacts and untracked `Ultimate_APK_Patch_GOAL_Adaptive_BOOST.txt` strictly excluded from git commits.
- [x] All persistent documentation registries harmonized to unified 14-app / 15-extension / `1,184`-patch Wave M evidence.
- [x] Ready for fast-forward merge into `main`, push to `origin/main`, and remote GitHub Actions (`CI`, `CodeQL`, `Release`) verification.
