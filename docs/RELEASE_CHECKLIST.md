# Pre-Release Engineering & Verification Checklist (`RELEASE_CHECKLIST.md`)

> **Verification Cycle:** **Wave L** — Universal 14-App Overhaul, Tinder `17.46.1` Migration, Native Turkish (`Türkçe` Issue #14) Across All 14 Apps, Aurora X0R v2.1, Discord `bootstrap.js` Hardening & Upstream Sync (atop `v1.63.0` / `1,104` patches)  
> **Verification Date:** `2026-12-08 (UTC+7)`  
> **Overall Release Readiness:** **GO / VERIFIED**

---

## 1. Automated Static, Build, Unit-Test & API Gates

| Gate | Command / Tool | Observed Result | Status |
|---|---|---|---|
| **Automated Quality, Non-Root, Secret & `I18N_BARE_CASE_FOLD` Gate** | `python scripts/portfolio_quality_gate.py --root . --strict-warnings` | `prod_files=2012`, `secret_files=2280`, `so_16kb=1/1`, `blockers=0`, `warnings=0` | **PASS** |
| **Discord ES5 / Strict-Mode / ReDoS Unit Tests** | `node scripts/test_discord_bootstrap.mjs` | All assertions green (exact 64-bit Snowflake, frozen/sealed/shared profile, startup call guard, `VOICE_STATE_UPDATES` self-scope, `<50ms` linear ReDoS) | **PASS** |
| **Device Coordinator Unit Tests** | `python scripts/test_device_coordinator.py` | `8 / 8` OK (`0.028s`) | **PASS** |
| **Full Multi-Module Gradle Tests, Assemble & AnimalSniffer API 26** | `.\gradlew.bat --no-daemon test :patches:assemble :patches:checkAndroidApi :patches:generatePatchesList` | **BUILD SUCCESSFUL (`1m 27s`, `768` actionable tasks)** — all **15 extension modules** + `shared-ui` (`AuroraDesignSystemTest`) + `:patches:test` (`ExtensionBridgeVerificationTest` 15 `.mpe`) PASS, **`0` AnimalSniffer API 26 violations** | **PASS** |

---

## 2. Independent Specialist Reviews (Final Sign-Offs)

| Specialist | Scope Audited | Findings Remediated | Final Verdict |
|---|---|---|---|
| **Independent `code-reviewer`** | Full `feat/wave-l-universal-overhaul` diff (`shared-ui/`, all 14 app extensions, Discord `bootstrap.js` & tests, Kotlin patch options, Tinder `17.46.1` migration) | Round 1: `3` Critical, `8` High, `6` Medium + nits — **17 / 17 + nits resolved** (ART-safe `ImageReader`/`Surface` GPU probe, Zalo `setRowNote`/`ZaloEnv`, Threads `resolveEffectiveAuroraLang`, Discord `voice_elapsed` + `lastCallTap = -1`, `AuroraTrDictionary` OOB/Wait guards, `AuroraMotion` BAL/OOM, pure backup parsers, all 8 Kotlin `defaultLanguage` `"tr"` options) | **Round 2: `APPROVE`** (`0 Critical / 0 Required / 0 Medium`) |
| **Independent `security-auditor`** | Full diff + non-root purity, DRM/auth/fair-play invariants, ReDoS, JSON backup allowlists, `Locale.ROOT` Turkish hygiene, GPU/process lifecycle, secret scan | Round 1 (`3M/3L/1I`) + Round 2 (`2` compile fixes) — **100% resolved** | **Round 3: `PASS` (`0 Critical / 0 High / 0 Medium / 0 Low`)** |

---

## 3. Verified Signed Patched APKs (17 / 17 Targets Across All 14 Apps)

Built with `morphe-desktop-2.6.3-all.jar patch --validate` (signed with `morphe.keystore`), verified with Android SDK Build Tools `36.0.0` (`apksigner verify`, `dexdump -c` on all **`271 / 271`** DEX files, `aapt2 dump permissions` diffed against stock showing **`0` forbidden permissions added**):

| # | Target | Package Name | Size (MB) | `dexdump -c` | `apksigner` | Added Forbidden Perms | Patched APK SHA-256 |
|---|---|---|---:|---:|---:|---:|---|
| 1 | **Tinder `17.46.1` (Stock Pkg)** | `com.tinder` | `92.75` | `13/13 PASS` | `RC=0` | `0` | `681F4AC305BE3145B291B06E06D4B0751147B59C9C902120335A363445B8EFBA` |
| 2 | **Tinder `17.46.1` (Clone)** | `com.tinder.x0r` | `92.75` | `13/13 PASS` | `RC=0` | `0` | `AE7C342B7B24B8EE7BE55B9982F079AF84646E4AF55CA508C25ABB9BEE2B9835` |
| 3 | **Tinder `17.45.0` (Compat)** | `com.tinder` | `103.45` | `13/13 PASS` | `RC=0` | `0` | `D5A6D151949BC638D80F20995FF65B446C5A3860A2882F565934A82F9980BBAF` |
| 4 | **Discord `356.11` (Clone)** | `com.discord.x0r` | `247.95` | `5/5 PASS` | `RC=0` | `0` | `C6AC0058A59CAF592344F79C99B0629BF48F35D23E77BB6A4CDEA6008BC9BC7C` |
| 5 | **Facebook `589.0.0.103.55` (Clone)** | `com.facebook.katana.x0r` | `136.07` | `36/36 PASS` | `RC=0` | `0` | `7100C8EE5C0F1F63EAEEBFF54A8EEF9BDF6361101E7B9ABEE8F98A039890EF7B` |
| 6 | **Google Photos `8.3.0` (Clone)** | `com.google.android.apps.photos.x0r` | `216.15` | `11/11 PASS` | `RC=0` | `0` | `ADC4149DC3B8376395D1928FD5C9B69FA8F05B71B7DF1D852876B24CF5785989` |
| 7 | **Instagram `457.0.0.55.73` (Clone)** | `com.instagram.x0r` | `169.15` | `36/36 PASS` | `RC=0` | `0` | `9A85B51E6445BB32597672B5DCA9D5C3B360612498835BAEE958AE728C0867E7` |
| 8 | **Google Maps `26.49.00` (Clone)** | `app.zaxor.android.apps.maps` | `267.09` | `14/14 PASS` | `RC=0` | `0` | `5FFBA30890FEB8E1C1F28CFC1D321B4301BED8C723C6E880FAAEF4C78BC68728` |
| 9 | **Zalo `26.12.01` (Clone)** | `com.zing.zalo.clone` | `178.60` | `8/8 PASS` | `RC=0` | `0` | `F1E20CAD1CDCDB5718B0C46B86335F8611E16CA340848FE3C776D8DC332F4DBE` |
| 10 | **Threads `457` ARM64 (Clone)** | `com.instagram.barcelona.zaxor` | `161.88` | `24/24 PASS` | `RC=0` | `0` | `938AAE6F1C6B2DBC91B0E7EF10184BA5F0E3C039E27052F598D04DFDE9E569CF` |
| 11 | **Threads `457` x86_64 (Emulator)** | `com.instagram.barcelona` | `173.93` | `24/24 PASS` | `RC=0` | `0` | `CDD4C939B4FF603D3F99F1457CC79CEE96B379F14257CBBC68A2DA32876D43B8` |
| 12 | **Messenger `589.0.0.118.98`** | `com.facebook.orca` | `114.37` | `21/21 PASS` | `RC=0` | `0` | `3513A72C5E8427BC588BE6CB1886B956D553A420C95126F922489F7315B2341D` |
| 13 | **Locket Widget `1.247.3`** | `com.locket.Locket` | `193.17` | `7/7 PASS` | `RC=0` | `0` | `6BB0282405CC91DDED679B8691A0AE9DF96B64C8417EBF6BCD8D4E2F6D22014B` |
| 14 | **SoundCloud `2026.12.03`** | `com.soundcloud.android` | `54.03` | `12/12 PASS` | `RC=0` | `0` | `39A1FFE51B3512817507853CE50CDA9D463A6E4C87C860756412CCCA24B49249` |
| 15 | **Netflix `9.95.0`** | `com.netflix.mediaclient` | `62.06` | `8/8 PASS` | `RC=0` | `0` | `AF3B7A9F141CFDD2BC9DC614198E09A369B1A686D8117079EDB5C8F2A938E98F` |
| 16 | **Spotify `9.2.6.2785`** | `com.spotify.music` | `155.70` | `16/16 PASS` | `RC=0` | `0` | `84DA1DE9ABB8C0D9194F3DACC1B49D36BA83C388FE298C1520C0E8BA5B355353` |
| 17 | **Chess.com `4.10.33`** | `com.chess` | `223.34` | `10/10 PASS` | `RC=0` | `0` | `7D7F8974F13ADBB9E116A971DDFF011E8A9C01B61F4B4106CAA586CD5F51ECDE` |

---

## 4. FIFO-Coordinated Dual-Device E2E Verification

Both exclusive device locks acquired, heartbeated, and cleanly released via `scripts/device_coordinator.py` (`active=null, queue_length=0` verified post-run on BOTH devices):

### A. Physical ARM64 Android 15 (`49d8c506`, Xiaomi 12T Pro `22081212G`, API 35, 120Hz)
- **14 / 14 Apps PASS (100% — `ART verify=Success`, `0` fatals, `0` VerifyErrors, personal stock Play Store apps 100% untouched):**
  - `Tinder 17.46.1 Clone` (`pid=14648`, `156.1 MB`) · `Discord Clone` (`pid=15327`, `328.7 MB`, `p50=5ms`) · `Facebook Clone` (`pid=16138`, `333.0 MB`, `196` frames, `p50=14ms`, `p95=15ms`) · `Photos Clone` (`pid=23596`, `180.1 MB`, `p50=5ms`) · `Instagram Clone` (`pid=24035`, `330.7 MB`, `p50=6ms`, `p95=12ms`) · `Maps 26.49 Clone` (`pid=24554`, `404.1 MB`, `p50=9ms`) · `Zalo Clone` (`pid=24838`, `341.8 MB`, `3.10%` jank, `p50=7ms`) · `Threads ARM64 Clone` (`pid=25672`, `250.9 MB`, `p50=6ms`) · `Messenger` (`pid=26116`, `284.2 MB`, `p50=5ms`) · `Locket` (`pid=26738`, `335.0 MB`, `2.62%` jank, `p50=5ms`, `p95=7ms`) · `SoundCloud` (`pid=27230`, `254.4 MB`, `p50=5ms`) · `Netflix` (`pid=27793`, `271.8 MB`, `2.22%` jank, `p50=6ms`, `p95=12ms`) · `Spotify` (`pid=28147`, `219.9 MB`) · `Chess` (`pid=28568`, `369.7 MB`, `ChessX0RSettingsActivity` foreground, `0.54%` jank, `p50=5ms`, `p95=5ms`, `p99=8ms`).

### B. Genuine Non-Root Android 12L Emulator (`127.0.0.1:16544`, `ASUS_AI2205_A`, API 32, `SU=NO_SU`)
- **14 / 15 Targets Live PID PASS (`0.00%` jank across EVERY rendered app, `ART verify=Success`, `0` fatals) + Facebook `ART verify=Success` (`0` Java fatals; ARM64-only `libdexload.so` verified live on `49d8c506` above):**
  - `Tinder 17.46.1 Stock` (`pid=31075`, `157.3 MB`, `0.00%` jank) · `Tinder 17.46.1 Clone` (`pid=31646`, `194.0 MB`, `0.00%` jank) · `Discord Clone` (`pid=31967`, `334.0 MB`, `0.00%` jank) · `Photos Clone` (`pid=32502`, `190.9 MB`, `0.00%` jank) · `Instagram Clone` (`pid=367`, `257.8 MB`) · `Maps 26.49 Clone` (`pid=546`, `345.9 MB`, `198` frames, `0.00%` jank) · `Zalo Clone` (`pid=887`, `268.5 MB`, `p50=5ms`, `0.00%` jank) · `Threads x86_64` (`pid=1554`, `227.4 MB`, `p50=5ms`, `0.00%` jank) · `Messenger` (`pid=2134`, `268.5 MB`, `0.00%` jank) · `Locket` (`pid=2646`, `293.3 MB`, `107` frames, `p50=5ms`, `0.00%` jank) · `SoundCloud` (`pid=2933`, `248.2 MB`, `p50=5ms`, `0.00%` jank) · `Netflix` (`pid=3270`, `276.2 MB`, `164` frames, `0.00%` jank) · `Spotify` (`pid=3736`, `256.0 MB`, `0.00%` jank) · `Chess` (`pid=4057`, `324.6 MB`, `ChessX0RSettingsActivity` foreground, `0.00%` jank).
- **Live Turkish (`Türkçe` — GitHub Issue #14) UI Smoke Test (`127.0.0.1:16544`, `SU=NO_SU`):** Cycled language chip in `ChessX0RSettingsActivity` (`AUTO → VI → TR`), confirmed live Turkish rendering (`76% AÇIK`, `TR`, `Ana Duraklatma`), **`0` fatals / `0` `IllegalAccessException`**, then restored cleanly to `AUTO`.

---

## 5. Git, Release & Remote CI Checklist
- [x] Branch `feat/wave-l-universal-overhaul` clean atop `v1.63.0` (`04ef482`); `gradle.properties` untouched so `release.yml` semantic-release auto-cuts `v1.64.0`.
- [x] Temporary scratch/APK artifacts and untracked `Ultimate_APK_Patch_GOAL_Adaptive_BOOST.txt` strictly excluded from git commits.
- [x] All persistent documentation registries harmonized to unified 14-app / 15-extension / 1,104-patch Wave L evidence.
- [x] Ready for fast-forward merge into `main`, push to `origin/main`, and remote GitHub Actions (`CI`, `CodeQL`, `Release`) verification.
