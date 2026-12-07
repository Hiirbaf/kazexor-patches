# Pre-Release Engineering & Verification Checklist (`RELEASE_CHECKLIST.md`)

> **Verification Cycle:** Universal Android 7–18 (API 24–38) Hardening, Aurora X0R v2 Compatibility, Bridge/Sync Test Completion & Quality Gate (rebased cleanly atop Wave J `v1.61.0` / `994` patches)  
> **Verification Date:** `2026-12-08 (UTC+7)`  
> **Overall Release Readiness:** **GO / VERIFIED**

---

## 1. Automated Static, Build, Unit-Test & API Gates

| Gate | Command / Tool | Observed Result | Status |
|---|---|---|---|
| **Automated Quality, Non-Root, Secret & Android 7–18 Gate** | `python scripts/portfolio_quality_gate.py --root . --strict-warnings` | `prod_files=1950`, `secret_files=2204`, `so_16kb=1/1`, `blockers=0`, `warnings=0` | **PASS** |
| **Device Coordinator Unit Tests** | `python scripts/test_device_coordinator.py` | `8 / 8` OK (`0.036s`) | **PASS** |
| **Full Multi-Module Gradle Tests, Assemble & AnimalSniffer API 26** | `.\gradlew.bat --no-daemon test :patches:assemble :patches:checkAndroidApi` | **`1,084 / 1,084` JUnit PASS** across all 12 extension modules + `patches` (`AuroraDesignSystemTest` `10/10`, `ChessCompatAndUpstreamTest` `3/3`, `ExtensionBridgeVerificationTest` all 12 `.mpe` & Maps/Maps-Car/Aurora, `MapsExtensionSyncTest`, `ThreadsExtensionSyncTest`, `ZaloExtensionSyncTest`), `0` AnimalSniffer API 26 violations | **PASS** |

---

## 2. Independent Specialist Reviews (Round 2 Sign-Off)

| Specialist | Scope Audited | Round 1 Findings | Round 2 Final Verdict |
|---|---|---|---|
| **Independent `code-reviewer`** | Full diff (`shared-ui/`, `extensions/{chess,locket,maps,maps-car,netflix,soundcloud}/`, `patches/src/test/`, `scripts/portfolio_quality_gate.py`) | `1` Critical, `3` High, `5` Medium, `5` Low — **14 / 14 resolved** | **`APPROVE`** (zero blocking regressions; all 6 test suites + AnimalSniffer + Quality Gate independently re-executed & verified) |
| **Independent `security-auditor`** | Full diff + non-root purity, DRM/auth/fair-play invariants, App Lock fail-closed, SSRF/injection, broadcast safety, secret scan | `1` High, `4` Medium, `2` Low — **7 / 7 resolved** (plus `INFO` regex polish applied) | **`PASS` (`0 Critical / 0 High / 0 Medium / 0 Low`)** |

---

## 3. Verified Signed Patched APKs (12 / 12 Targets Across All 11 Apps)

Built with `morphe-desktop-2.6.3-all.jar patch --validate` (signed with `morphe.keystore`), verified with Android SDK Build Tools `36.0.0` (`apksigner verify`, `dexdump -c` on all **`187 / 187`** DEX files, `aapt2 dump permissions` diffed against stock showing **`0` forbidden permissions added**):

| # | Target | Package Name | Size (Bytes) | `dexdump -c` | `apksigner` | Added Forbidden Perms | Patched APK SHA-256 |
|---|---|---|---:|---:|---:|---:|---|
| 1 | **Messenger** | `com.facebook.orca` | `119,900,702` | `21/21 PASS` | `RC=0` | `0` | `05DF768217CC448305F7098EFA11A46FE83FD4867A37FFF13CA2F0B8432E006C` |
| 2 | **Zalo** | `com.zing.zalo` | `187,212,239` | `8/8 PASS` | `RC=0` | `0` | `FBDF514337BD173A96091E2225F875671A3484FAC94412ADCA73BA8C0D33385C` |
| 3 | **Locket Widget** | `com.locket.Locket` | `202,537,473` | `7/7 PASS` | `RC=0` | `0` | `11DCB06579FEC19B5D3DD41E1B248321F9637E77501A492B2AE8F9476D5345EA` |
| 4 | **Google Maps** | `app.zaxor.android.apps.maps` | `105,899,879` | `14/14 PASS` | `RC=0` | `0` | `CE1BA37FEA4CBABCDE1B424DE87673C4B0105202A10D1F607D64BA1FAA74961A` |
| 5 | **Instagram** | `com.instagram.android` | `179,556,001` | `36/36 PASS` | `RC=0` | `0` | `E657E3AA977212FC157F9E64E9EF49C5C884BC4976087B90173C1DED99670E18` |
| 6 | **SoundCloud** | `com.soundcloud.android` | `56,617,514` | `10/10 PASS` | `RC=0` | `0` | `A72E2242E5A61F4742786AFACDC696E69457012EF0C682950148A9F49ACB755E` |
| 7 | **Netflix** | `com.netflix.mediaclient` | `65,062,665` | `8/8 PASS` | `RC=0` | `0` | `11C88737B34F92BE2611EDAD776BA2C622DC32802659D030714539CA6286BDB2` |
| 8 | **Threads (arm64)** | `com.instagram.barcelona` | `169,597,907` | `23/23 PASS` | `RC=0` | `0` | `4CF0CC48C39EFF668BC8DBDE094E2039831A253C84B6743FCD2E723D96DCB310` |
| 9 | **Threads (x86_64)** | `com.instagram.barcelona` | `182,344,531` | `23/23 PASS` | `RC=0` | `0` | `E89FDDD82D86D8BA3DE188BFDD9AE5E3B75A6C39DA20F6766C1683D990260E41` |
| 10 | **Chess.com** | `com.chess` | `234,166,403` | `10/10 PASS` | `RC=0` | `0` | `2CA4E817C2179F5B34CF213489EE0CE538CB59019F155B7D4D7F535D5308FE4D` |
| 11 | **Spotify** | `com.spotify.music` | `163,230,894` | `16/16 PASS` | `RC=0` | `0` | `41361E9135914CDEC2A8FFD5BB83CC60279E9C9E1454D48803F3F1634D0D4AA4` |
| 12 | **Tinder** | `com.tinder` | `108,422,480` | `11/11 PASS` | `RC=0` | `0` | `76978BAC02E37790BC0682E7DB44E21EA1EC5886CF826FDA138DA8DB228E5D33` |

---

## 4. FIFO-Coordinated Dual-Device E2E Verification

Both locks acquired & cleanly released via `scripts/device_coordinator.py` (`active=null, queue_length=0` verified post-run):

### A. Genuine Non-Root Android 12L Emulator (`127.0.0.1:16544`, `ASUS_AI2205_A`, API 32, `SU=NO_SU`)
- **10 / 11 Apps Live PID PASS + Maps `ART verify=True` (`0` fatals across all 11 apps, `u:r:untrusted_app` SELinux verified, `0.00%` jank):**
  - `Locket` (`pid=16847`, `294.3 MB`, `0.00%` jank) · `Chess` (`pid=17379`, `dl=True`, `318.9 MB`, `0.00%` jank, `p50=5ms`) · `Netflix` (`pid=17711`, `NetflixSettingsActivity` foreground, `268.5 MB`, `0.00%` jank, `p50=6ms`) · `SoundCloud` (`pid=18219`, `SoundCloudSettingsActivity` foreground, `271.9 MB`, `0.00%` jank, `p50=5ms`) · `Messenger` (`pid=18751`, `MessengerSettingsActivity` foreground, `268.4 MB`, `0.00%` jank, `p50=5ms`) · `Instagram` (`pid=19427`, `InstagramSettingsActivity` foreground, `231.5 MB`, `0.00%` jank) · `Threads x86_64` (`pid=20233`, `dl=True`, `199.9 MB`, `0.00%` jank) · `Spotify` (`pid=20826`, `276.4 MB`, `0.00%` jank) · `Tinder` (`pid=21187`, `211.7 MB`, `0.00%` jank) · `Zalo` (`pid=21484`, `248.3 MB`, `0.00%` jank, `p50=5ms`) · `Maps` (`ART verify=True`, `0` fatals; arm64-only build verified live on ARM64 hardware below).

### B. Physical ARM64 Android 15 (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, 120Hz)
- **7 / 7 Non-Pre-Installed Targets PASS (`0` fatals, `0` VerifyErrors, `0` cutout crashes; personal stock Zalo/Spotify/Tinder/Messenger 100% untouched):**
  - `Locket` (`pid=24953`, `317.8 MB`, `2.40%` jank, `p50=5ms`) · `Maps` (`pid=25616`, `MapsActivity` foreground, `352.3 MB`, `p50=6ms`) · `Chess` (`pid=25997`, `ChessX0RSettingsActivity` foreground, `386.3 MB`, `1.26%` jank, `p50=5ms`) · `Netflix` (`pid=27493`, `NetflixSettingsActivity` foreground, `299.0 MB`, `2.70%` jank, `p50=6ms`) · `SoundCloud` (`pid=27871`, `SoundCloudSettingsActivity` foreground, `331.6 MB`, `3.70%` jank, `p50=7ms`) · `Instagram` (`pid=28301`, `InstagramSettingsActivity` foreground, `412.8 MB`, `4.12%` jank, `p50=5ms`) · `Threads ARM64` (`pid=28893`, `267.4 MB`, `2.06%` jank, `p50=6ms`).

---

## 5. Git, Release & Remote CI Checklist
- [x] Rebased cleanly onto `origin/main` (`v1.61.0` `33ce049` / Wave J `994` patches) with zero conflicts.
- [x] Temporary scratch/APK artifacts excluded from repository (`git status` clean).
- [x] All 8 required persistent documentation registries created/updated with strictly observed facts.
- [x] Ready for push to `origin/main` and remote GitHub Actions (`CI`, `CodeQL`, `Release`) verification.
