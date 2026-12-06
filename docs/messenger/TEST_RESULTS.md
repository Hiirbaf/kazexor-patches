# Messenger X0R — Automated & Real-Device Verification Results

All test results below are bound strictly to the final verified 51-patch Messenger X0R Quicksnap + 100% VI/EN suite built from branch `feat/messenger-quicksnap-suite`.

## 1. Verified Final Build Artifacts & Checksums

| Artifact | Size (bytes) | SHA-256 | Signature & Bytecode Verification |
| :--- | ---: | :--- | :--- |
| Stock APK (`com.facebook.orca` `589.0.0.118.98`, `versionCode 347826165`) | `186,915,162` | `8C47C0B71841075E076FBD46998017914DFCDC5472A57FBBDCFECDB1EA4CE97E` | Meta v3.1 (`911d6044...`) + Legacy (`e3f9e1e0...`) |
| **Patched APK — Full All-51 Vietnamese Default (`messenger-x0r-589-all51-vi.apk`, `-O defaultLanguage=vi`)** | `119,061,022` | `3291C51E4AC13220D4D60C048B7E13CACD3F6EA2A9FFC3BA3492AAE328ADB766` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Full All-51 Bilingual (`messenger-x0r-589-all51.apk`)** | `119,061,022` | `46B1F6ABB9BC691618BFBDFD684F6ED2CC0D1B203A2F09AD2BBD82A55A8D7FC0` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Default-34 Vietnamese Default (`messenger-x0r-589-default34-vi.apk`, `-O defaultLanguage=vi`)** | `118,966,814` | `624C0A58C8271F9F13114837CB8B1A228CDF86641543CB1F800197E753E42BF8` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Default-34 Bilingual (`messenger-x0r-589-default34.apk`)** | `118,966,814` | `AFC52C0514170C15962F239A76FC563C224ACB5A74E805C367FE13C13F1DFEAC` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |

---

## 2. Static, Unit, Contract, API & Bytecode Gates

| Gate | Command / Tool | Outcome | Details |
| :--- | :--- | :---: | :--- |
| Extension JUnit 4 Suite | `:extensions:messenger:test` | **PASS** | Covers Quicksnap/View Once replay & `SCREENSHOT` vs `SEEN` separation, Auto-Save JSON round-trip, photo/video URL resolution & `uriPriorityScore`, Select All header-skipping/idempotency/`isSearchMode`/`PICKER_STACK` re-render & detach restoration, 100% pure VI/EN catalog & dynamic `MessageLog` formatting, VI diacritic folding, Master Pause, conflict guard, 25MB video passthrough cap, and MQTT/Meta AI filters. |
| Patch Contract & Non-Root Hygiene Suite | `:patches:test` (entire repository) | **PASS** | All multi-app tests + `MessengerExtensionSyncTest` (51 unique Messenger patches, 50/50 1:1 feature ID sync, all 9 `MessengerQuicksnapHelpers` + 42 `MessengerRuntime` DEX bridges verified, Meta signatures verified, 0 forbidden root/Xposed references). |
| Android API 26 Compatibility | `:patches:checkAndroidApi` (AnimalSniffer) | **PASS** | `0` API violations after D8 desugaring. |
| Independent Code & Bytecode Review | 3-Round Adversarial Audit | **APPROVED** | All 12 Round-1 findings + 4 Round-2 findings + 3 polishes fixed and verified against live `589.0.0.118.98` DEX bytecode (`0` CRITICAL/HIGH/MEDIUM/LOW remaining). |
| Strict Patch Application (All-51 & Default-34, VI & Auto) | `morphe-desktop-2.6.3-all.jar patch --validate` | **PASS** | `51 / 51` patches (`0` errors) and `34 / 34` default-ON patches (`0` errors); `-O defaultLanguage=vi` verified as `const-string v0, "msg_language=vi"` in `MessengerApplication.onCreate`. |
| DEX Structural & Checksum Audit | `dexdump -c` on all 21 output DEX files | **PASS** | `21 / 21` DEX files passed (`0` failures) on all 4 signed APKs. |
| SDK `d8` Verification on New/Modified DEXes | `d8 --min-api 28` on extension & patched DEXes | **PASS** | Exit code `0` on all 4 signed APKs. *(Note: Stock unmodified Meta `classes15.dex` triggers an internal NPE in R8 `8.10.9-dev`; verified cleanly via `dexdump -c` and on-device ART `dex2oat`.)* |

---

## 3. Coordinated Real-Device Verification Matrix

All physical and non-root device testing acquired exclusive per-serial FIFO locks on BOTH host coordinators (`scripts/device_coordinator.py` and `tools/device-coordinator/zaxor_device_coordinator.py`), avoided disruptive global ADB commands and `logcat -c`, and verified clean teardown.

### 3A. Rooted Android 15 Physical Device (`Xiaomi 22081212G`, Serial `49d8c506`, SDK 35)

| Test Scenario | Final All-51 VI (`3291C51E...`) | Evidence |
| :--- | :---: | :--- |
| Clean Install (`adb install -r -d`) | **PASS** (`17.17s`) | `Success`; `versionCode=2147483647`, `versionName=589.0.0.118.98`. |
| ART `dex2oat` Verify (`-m verify -f`) & Speed-Profile (`-m speed-profile -f`) | **PASS** (`4.04s` / `24.32s`) | `Success` across all 21 DEX files on Android 15 ART. |
| Cold Launch (`com.facebook.orca`) | **PASS** (`pid 17225`) | Resumed cleanly with zero crashes or ANRs. |
| Extension Init Log (`ZaxorMessenger`) | **PASS** (`applied=50`) | `Messenger X0R initialized (applied=50, safeMode=false)`. |
| Localized Dynamic Launcher Shortcut (`ShortcutManager`) | **PASS** | Registered `zaxor_messenger_x0r_settings` (`longLabel=Cài đặt Messenger X0R`). |
| Cold-Start Deep Link (`zaxor-messenger://settings`) | **PASS** | Opened directly in Vietnamese (`initial_lang_label="Tiếng Việt"`, splash hijack bypassed). |
| 100% Pure Vietnamese Full Scroll Audit | **PASS** | Reached bottom; **94 unique VI UI strings audited, `0` English leaks**. |
| Pure EN Audit, 3-Way Language Round-Trip, Master Pause, Notes 500 & Message Log | **PASS** | Verified on `49d8c506` (`0` VI leaks in EN mode, `Tiếng Việt ↔ English ↔ Tự động`, Master Pause `true/false`, Notes 500 chip, Message Log modal). |
| Backup JSON Export / Valid Import (`49` settings) / Corrupted JSON Fuzzing | **PASS** | Exported valid schema v1, imported `49` settings cleanly, rejected/handled fuzzed JSON without crash. |
| Persistence Across `am force-stop` + Lifecycle Torture (Dark/Light + 3x Home/Resume) | **PASS** (`pid 18323`) | Settings persisted across force-stop; zero `WindowLeaked` or crashes across config changes. |
| Warm Relaunch & Idle CPU / Memory | **PASS** | `pid 18323`, **`0.0%` process CPU** (`768%idle`), `TOTAL PSS: 305,220 KB`. |
| Full Timestamp-Scoped Logcat Audit | **PASS** | `0` fatal exceptions, `0` `VerifyError`/`NoSuchMethodError`/`NoClassDefFoundError`, `0` ANRs, `0` `WindowLeaked`. |

### 3B. Genuine Non-Root Android 12 Device (`Asus ASUS_AI2205_A`, Serial `127.0.0.1:16544`, SDK 32, `release-keys`, `ro.debuggable=0`, `NO_SU`)

See [`NON_ROOT_COMPATIBILITY.md`](NON_ROOT_COMPATIBILITY.md) for the complete non-root evidence table (`Final All-51 VI` APK `3291C51E4AC13220D4D60C048B7E13CACD3F6EA2A9FFC3BA3492AAE328ADB766`):
- **Install**: PASS (`9.33s`)
- **ART Verify / Speed-Profile**: PASS (`10.41s` / `11.7s`)
- **Cold Launch + Init + Localized Shortcut + Cold-Start Deep Link**: PASS (`applied=50, safeMode=false`, `longLabel=Cài đặt Messenger X0R`, `initial_lang_label="Tiếng Việt"`)
- **100% Pure VI Full Scroll Audit**: PASS (**117 unique VI strings audited, `0` English leaks**)
- **Export/Import JSON + Corrupted JSON Fuzzing + Diagnostics Modal (`(Trống — chưa có nhật ký chẩn đoán)`) + Reset Confirm Dialog**: PASS
- **Diacritic-Free VI Search (`"chon tat ca"`) + Quicksnap Suite Toggles + Bidirectional Conflict Guard + Lifecycle Torture**: PASS (both conflict-guard directions verified in logcat)
- **Warm Relaunch & Perf**: PASS (`0.0%` CPU, `400%idle`, `TOTAL PSS: 242,531 KB`)
- **Logcat Audit**: PASS (`0` fatals, `0` verify errors, `0` ANRs, `0` `WindowLeaked`)
