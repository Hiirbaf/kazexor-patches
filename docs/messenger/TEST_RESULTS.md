# Messenger X0R — Automated & Real-Device Verification Results (`96` Modular Patches • Wave 2)

All test results below are bound strictly to the final verified **96-patch Messenger X0R Wave 2 Morphe Ultimate** suite (after all **39 dual-adversarial-review fixes** were applied and verified across 4 signed APKs and 2 real devices).

## 1. Verified Final Build Artifacts & Checksums

| Artifact | Size (bytes) | SHA-256 | Signature & Bytecode Verification |
| :--- | ---: | :--- | :--- |
| Stock APK (`com.facebook.orca` `589.0.0.118.98`, `versionCode 347826165`) | `186,915,162` | `8C47C0B71841075E076FBD46998017914DFCDC5472A57FBBDCFECDB1EA4CE97E` | Meta v3.1 (`911d6044...`) + Legacy (`e3f9e1e0...`) |
| **Patched APK — Full All-96 Vietnamese Default (`messenger-x0r-589-all96-vi.apk`, `-e "Settings menu" -O defaultLanguage=vi`)** | `119,540,254` | `0A0354D85E858AD8180A6936FC59FB62E88EB4E55B78AA916B67E3570501C27B` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Full All-96 Bilingual (`messenger-x0r-589-all96.apk`)** | `119,540,254` | `DA227F40560130C23F7343640B0DDA0DB3E8EAA1624CAC85F4AB2D373DC6B588` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Default-77 Vietnamese Default (`messenger-x0r-589-default77-vi.apk`, `-e "Settings menu" -O defaultLanguage=vi`)** | `119,446,046` | `F133FF90572D59E44E42CA7BE6484BF87FFF52F03E3B36E76B961FF6399C7E6B` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |
| **Patched APK — Default-77 Bilingual (`messenger-x0r-589-default77.apk`)** | `119,446,046` | `90F9E7B8AEB219E177F2A14F04E3BAADE704DFE37D56105E636DDDCA6304486A` | `apksigner verify`: **PASS** (v2); `dexdump -c` `21/21` **PASS**; `d8 --min-api 28` **RC=0** |

---

## 2. Static, Unit, Contract, API & Bytecode Gates

| Gate | Command / Tool | Outcome | Details |
| :--- | :--- | :---: | :--- |
| Extension JUnit 4 Suite | `:extensions:messenger:test` | **PASS** | Covers all 95 `MessengerPatchFeature` entries (100% pure VI/EN), Wave 2 helpers (overflow-safe 64-bit `sefd` box walker `Long.MAX_VALUE` regression, `isMessageLogActive` with `HIDE_KEYWORD_MESSAGES || AUTO_REPLY`, `LOCAL_READ_STATE` reconciliation, Auto Reply bounded pool/cooldown, Bold/Italic Unicode mapping, Refresh Rate `0 Hz` restore), Quicksnap/View Once replay & save, Select All, diacritic folding, Master Pause, conflict guard, and JSON backup round-trip. |
| Patch Contract & Non-Root Hygiene Suite | `:patches:test` (entire repository) | **PASS** | All multi-app tests + `MessengerExtensionSyncTest` (96 unique Messenger patches, 95/95 1:1 feature ID sync, all DEX bridges across 16 extension classes verified, Meta signatures verified, `0` hardcoded `LX/*`, `0` hardcoded MobileConfig/FRSC IDs, `0` forbidden root/Xposed references). |
| Android API 26 Compatibility | `:patches:checkAndroidApi` (AnimalSniffer) | **PASS** | `0` API violations after D8 desugaring. |
| Dual Independent Adversarial Reviews | Java Extension (`46fa69f3`) + Kotlin Bytecode (`558db935`, audited against emitted 21 DEXes) | **APPROVED** | All **39 findings** (`6` CRITICAL, `14` HIGH, `12` MEDIUM, `7` LOW) fixed and re-verified (`0` open findings). |
| Strict Patch Application (All-96 & Default-77, VI & Auto) | `morphe-desktop-2.6.3-all.jar patch --validate` | **PASS** | `96 / 96` patches (`0` errors, `0` warnings) and `77 / 77` default-ON patches (`0` errors); `-e "Settings menu" -O defaultLanguage=vi` verified as `const-string v0, "msg_language=vi"` inside emitted DEX. |
| DEX Structural & Checksum Audit | `dexdump -c` on all 21 output DEX files | **PASS** | `21 / 21` DEX files passed (`0` failures) across all 4 signed APKs. |
| SDK `d8` Verification on New/Modified DEXes | `d8 --min-api 28` on extension & patched DEXes | **PASS** | Exit code `0` on all 4 signed APKs. *(Stock unmodified Meta `classes15.dex` triggers an internal NPE in R8 `8.10.9-dev`; verified cleanly via `dexdump -c` and on-device ART `dex2oat`.)* |

---

## 3. Coordinated Real-Device Verification Matrix (`OVERALL_TORTURE_E2E_PASS=True` on BOTH Devices)

All physical and non-root device testing acquired exclusive per-serial FIFO locks on BOTH host coordinators (`scripts/device_coordinator.py` and `tools/device-coordinator/zaxor_device_coordinator.py`), avoided disruptive global ADB commands and `logcat -c`, and verified clean coordinator release (`active: null, queue_length: 0` on both serials).

### 3A. Rooted Android 15 Physical Device (`Xiaomi 22081212G`, Serial `49d8c506`, SDK 35)

| Test Scenario | Final All-96 VI (`0A0354D8...`) | Evidence |
| :--- | :---: | :--- |
| Clean Install (`adb install -r -d`) | **PASS** (`17.66s`) | `Success`; `versionCode=2147483647`, `versionName=589.0.0.118.98`. |
| ART `dex2oat` Verify (`-m verify -f`) & Speed-Profile (`-m speed-profile -f`) | **PASS** (`4.11s` / `24.42s`) | `Success` across all 21 DEX files on Android 15 ART. |
| Cold Launch (`com.facebook.orca`) | **PASS** (`pid 4346`) | Resumed cleanly with zero crashes or ANRs. |
| Extension Init Log (`ZaxorMessenger`) | **PASS** (`applied=95`) | `Messenger X0R initialized (applied=95, safeMode=false)`. |
| Localized Dynamic Launcher Shortcut (`ShortcutManager`) | **PASS** | Registered `zaxor_messenger_x0r_settings` (`longLabel=Cài đặt Messenger X0R`). |
| Cold-Start Deep Link (`zaxor-messenger://settings`) | **PASS** | Opened directly in Vietnamese (`initial_lang_label="Tiếng Việt"`, splash hijack bypassed). |
| 100% Pure Vietnamese Full Scroll Audit | **PASS** | Reached bottom; **164 unique VI UI strings audited, `0` English leaks**. |
| Pure EN Audit & 3-Way Language Round-Trip | **PASS** | `0` VI leaks in EN mode; `Tiếng Việt ↔ English ↔ Tự động` round-trip verified. |
| Backup JSON Export / Valid Import / Corrupted JSON Fuzzing | **PASS** | Exported valid schema v1, imported cleanly, safely handled corrupted JSON without crash. |
| Diagnostics Modal (VI), Reset Confirm Dialog (VI), Master Pause, Message Log, Notes 500 & Auto-Save | **PASS** | Verified localized empty diagnostics state (`Trống — chưa có nhật ký chẩn đoán`), Reset confirm dialog, Master Pause `true`/`false`, Message Log modal, `500 ký tự` chip, and `Tự động lưu Quicksnap`. |
| Wave 2 Modals (VI): Hidden Words, Auto Reply & Custom Home Header | **PASS** | All 3 Wave 2 dialogs opened cleanly in pure Vietnamese and dismissed cleanly. |
| Diacritic-Free Search (`"chon tat ca"` & `"tu dong tra loi"`), Quicksnap Suite & Bidirectional Conflict Guard | **PASS** | Both Wave 1 & Wave 2 diacritic-free queries matched; Quicksnap toggles & both conflict-guard directions logged cleanly. |
| Persistence Across `am force-stop` + Lifecycle Torture (Dark/Light + 3x Home/Resume) | **PASS** (`pid 8502`) | Settings persisted across force-stop; `0` `WindowLeaked` or crashes across config changes. |
| Warm Relaunch & Idle CPU / Memory | **PASS** | `pid 8502`, **`0.0%` process CPU** (`768%idle`), `TOTAL PSS: 328,354 KB`. |
| Full Timestamp-Scoped Logcat Audit | **PASS** | `0` fatal exceptions, `0` `VerifyError`/`NoSuchMethodError`/`NoClassDefFoundError`, `0` ANRs, `0` `WindowLeaked`. |
| Teardown | **PASS** | Kept installed on user device (`49d8c506`) as requested; both FIFO locks released cleanly. |

### 3B. Genuine Non-Root Android 12 Device (`Asus ASUS_AI2205_A`, Serial `127.0.0.1:16544`, SDK 32, `release-keys`, `ro.debuggable=0`, `NO_SU`)

See [`NON_ROOT_COMPATIBILITY.md`](NON_ROOT_COMPATIBILITY.md) for the complete non-root evidence table (`Final All-96 VI` APK `0A0354D85E858AD8180A6936FC59FB62E88EB4E55B78AA916B67E3570501C27B`):
- **Install**: PASS (`11.70s`)
- **ART Verify / Speed-Profile**: PASS (`12.04s` / `10.66s`)
- **Cold Launch + Init + Localized Shortcut + Cold-Start Deep Link**: PASS (`pid 21097`, `applied=95, safeMode=false`, `longLabel=Cài đặt Messenger X0R`, `initial_lang_label="Tiếng Việt"`)
- **100% Pure VI Full Scroll Audit**: PASS (**203 unique VI strings audited, `0` English leaks**)
- **Pure EN Audit + 3-Way Language Round-Trip + JSON Export/Import/Fuzzing + Diagnostics (VI Empty) + Reset Confirm**: PASS
- **Master Pause + Message Log + Notes 500 + Auto-Save + All 3 Wave 2 Modals (Hidden Words, Auto Reply, Home Header)**: PASS
- **Diacritic-Free VI Search (`"chon tat ca"` & `"tu dong tra loi"`) + Quicksnap Suite Toggles + Bidirectional Conflict Guard + Lifecycle Torture**: PASS
- **Warm Relaunch & Perf**: PASS (`pid 23195`, **`0.0%` CPU**, `396%idle`, `TOTAL PSS: 268,623 KB`)
- **Logcat Audit & Teardown**: PASS (`0` fatals, `0` verify errors, `0` ANRs, `0` `WindowLeaked`; cleanly uninstalled & both FIFO locks released)
